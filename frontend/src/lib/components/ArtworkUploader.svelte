<script lang="ts">
	import { requestArtworkUpload } from '#lib/graphql/media.ts';
	import { GraphQLError } from '#lib/graphql/errors.ts';
	import { ARTWORK_MAX_MB, ARTWORK_TYPES, HELPER } from '#lib/helper/helper.ts';
	import { UploadError, uploadWithProgress } from '#lib/upload.ts';

	type Props = {
		initialUrl?: string | null;
		onUploaded: (movieArtId: string) => void;
		onUploadingChange?: (busy: boolean) => void;
		onRemoved: () => void;
	};

	let { initialUrl = null, onUploaded, onRemoved, onUploadingChange }: Props = $props();

	type Status = 'idle' | 'uploading' | 'done' | 'error';

	let status: Status = $state('idle');
	let progress = $state(0);
	let errorMessage: string | null = $state(null);
	let previewUrl: string | null = $state(null);
	let removedInitial = $state(false);
	let lastFile: File | null = $state(null);
	let controller: AbortController | null = null;

	let shownUrl = $derived(previewUrl ?? (removedInitial ? null : initialUrl));

	$effect(() => {
		const url = previewUrl;
		return () => {
			if (url) URL.revokeObjectURL(url);
		};
	});

	$effect(() => {
		onUploadingChange?.(status === 'uploading');
	});

	function messageFor(error: unknown): string {
		if (error instanceof GraphQLError) return error.userMessage;
		if (error instanceof UploadError) {
			return error.reason === 'network'
				? 'The upload could not reach storage. Check your connection and try again.'
				: 'The upload was rejected. Please try again.';
		}
		return 'Something went wrong while uploading. Please try again.';
	}

	async function startUpload(file: File) {
		const problem = HELPER.validateArtworkFile(file);
		if (problem) {
			errorMessage = problem;
			status = 'error';
			lastFile = null;
			return;
		}

		const current = new AbortController();
		controller = current;
		lastFile = file;
		errorMessage = null;
		progress = 0;
		status = 'uploading';

		try {
			const upload = await requestArtworkUpload(file.type, (input, init) =>
				fetch(input, { ...init, signal: current.signal })
			);
			await uploadWithProgress({
				url: upload.uploadUrl,
				file,
				contentType: file.type,
				signal: current.signal,
				onProgress: (percent) => (progress = percent)
			});

			previewUrl = URL.createObjectURL(file);
			removedInitial = false;
			status = 'done';
			onUploaded(upload.movieArtId);
		} catch (error) {
			if (current.signal.aborted) {
				status = 'idle';
				return;
			}
			errorMessage = messageFor(error);
			status = 'error';
		} finally {
			if (controller === current) controller = null;
		}
	}

	function handleFileChange(event: Event) {
		const input = event.currentTarget as HTMLInputElement;
		const file = input.files?.[0];
		input.value = '';
		if (file) startUpload(file);
	}

	function cancel() {
		controller?.abort();
	}

	function retry() {
		if (lastFile) startUpload(lastFile);
	}

	function remove() {
		previewUrl = null;
		removedInitial = true;
		lastFile = null;
		errorMessage = null;
		status = 'idle';
		onRemoved();
	}
</script>

<div class="space-y-3">
	<div class="relative aspect-2/3 w-40 overflow-hidden rounded-lg bg-slate-100">
		{#if shownUrl}
			<img src={shownUrl} alt="Artwork preview" class="size-full object-cover" />
		{:else}
			<div class="flex size-full items-center justify-center text-sm text-slate-500">
				No artwork
			</div>
		{/if}

		{#if status === 'uploading'}
			<div
				class="absolute inset-0 flex items-center justify-center bg-white/70 text-sm font-medium"
			>
				{progress}%
			</div>
		{/if}
	</div>

	{#if status === 'uploading'}
		<div
			role="progressbar"
			aria-label="Uploading artwork"
			aria-valuemin="0"
			aria-valuemax="100"
			aria-valuenow={progress}
			class="h-2 w-40 overflow-hidden rounded-full bg-slate-200"
		>
			<div class="h-full bg-brand-600 transition-[width]" style:width="{progress}%"></div>
		</div>
	{/if}

	<div class="flex flex-wrap items-center gap-2">
		<label
			class="btn btn-secondary cursor-pointer focus-within:outline-2 focus-within:outline-offset-2 focus-within:outline-brand-600 {status ===
			'uploading'
				? 'pointer-events-none opacity-50'
				: ''}"
		>
			{shownUrl ? 'Replace artwork' : 'Choose artwork'}
			<input
				type="file"
				accept={ARTWORK_TYPES.join(',')}
				class="sr-only"
				disabled={status === 'uploading'}
				onchange={handleFileChange}
			/>
		</label>

		{#if status === 'uploading'}
			<button type="button" class="btn btn-secondary" onclick={cancel}>Cancel</button>
		{:else if shownUrl}
			<button type="button" class="btn btn-secondary" onclick={remove}>Remove</button>
		{/if}
	</div>

	<p class="text-xs text-slate-500">
		JPEG, PNG or WebP, up to {ARTWORK_MAX_MB} MB.
	</p>

	{#if status === 'error' && errorMessage}
		<div role="alert" class="text-sm text-red-700">
			{errorMessage}
			{#if lastFile}
				<button type="button" class="ml-1 font-medium underline" onclick={retry}>Try again</button>
			{/if}
		</div>
	{/if}

	<div class="sr-only" role="status" aria-live="polite">
		{status === 'done' ? 'Artwork uploaded' : ''}
	</div>
</div>
