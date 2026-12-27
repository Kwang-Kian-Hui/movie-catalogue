<script lang="ts">
	import { untrack } from 'svelte';
	import ArtworkUploader from '#lib/components/ArtworkUploader.svelte';
	import FormField from '#lib/components/FormField.svelte';
	import { GraphQLError } from '#lib/graphql/errors.ts';
	import { HELPER } from '#lib/helper/helper.ts';
	import {
		DESCRIPTION_MAX_LENGTH,
		MOVIE_STATUSES,
		firstInvalidField,
		toMovieInput,
		validateMovieForm,
		type MovieFormValues
	} from '#lib/movie-form.ts';
	import type { Genre, MovieInput } from '#lib/types/movie.ts';

	type Props = {
		initial: MovieFormValues;
		initialArtUrl?: string | null;
		initialArtId?: string | null;
		genres: Genre[];
		submitLabel: string;
		cancelHref: string;
		onSubmit: (input: MovieInput) => Promise<void>;
	};

	let {
		initial,
		initialArtUrl = null,
		initialArtId = null,
		genres,
		submitLabel,
		cancelHref,
		onSubmit
	}: Props = $props();

	// The form edits its own copy: later changes to the props must not overwrite what the user typed.
	let values: MovieFormValues = $state(
		untrack(() => ({ ...initial, genreIds: [...initial.genreIds] }))
	);
	let movieArtId: string | null = $state(untrack(() => initialArtId));

	let attempted = $state(false);
	let submitting = $state(false);
	let uploading = $state(false);
	let formError: string | null = $state(null);

	let errors = $derived(attempted ? validateMovieForm(values) : {});
	let busy = $derived(submitting || uploading);

	async function handleSubmit(event: SubmitEvent) {
		event.preventDefault();
		if (busy) return;

		attempted = true;
		const firstInvalid = firstInvalidField(validateMovieForm(values));
		if (firstInvalid) {
			document.getElementById(`field-${firstInvalid}`)?.focus();
			return;
		}

		submitting = true;
		formError = null;
		try {
			await onSubmit(toMovieInput(values, movieArtId));
		} catch (error) {
			formError =
				error instanceof GraphQLError
					? error.userMessage
					: 'Something went wrong. Please try again.';
		} finally {
			submitting = false;
		}
	}

	const inputClass = 'w-full rounded-md border-slate-300';
</script>

<form novalidate onsubmit={handleSubmit} class="space-y-6">
	{#if formError}
		<div role="alert" class="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800">
			{formError}
		</div>
	{/if}

	<div class="grid gap-8 md:grid-cols-[auto_1fr]">
		<div>
			<p class="mb-2 text-sm font-medium text-slate-700">Artwork</p>
			<ArtworkUploader
				initialUrl={initialArtUrl}
				onUploaded={(id) => (movieArtId = id)}
				onRemoved={() => (movieArtId = null)}
				onUploadingChange={(isUploading) => (uploading = isUploading)}
			/>
		</div>

		<div class="space-y-4">
			<FormField id="field-title" label="Title" error={errors.title}>
				<input
					id="field-title"
					type="text"
					class={inputClass}
					bind:value={values.title}
					aria-invalid={errors.title ? 'true' : undefined}
					aria-describedby={errors.title ? 'field-title-error' : undefined}
				/>
			</FormField>

			<div class="grid gap-4 sm:grid-cols-2">
				<FormField id="field-releaseDate" label="Release date" error={errors.releaseDate}>
					<input
						id="field-releaseDate"
						type="date"
						class={inputClass}
						bind:value={values.releaseDate}
						aria-invalid={errors.releaseDate ? 'true' : undefined}
						aria-describedby={errors.releaseDate ? 'field-releaseDate-error' : undefined}
					/>
				</FormField>

				<FormField
					id="field-duration"
					label="Duration (minutes)"
					error={errors.duration}
				>
					<input
						id="field-duration"
						type="text"
						inputmode="numeric"
						class={inputClass}
						bind:value={values.duration}
						aria-invalid={errors.duration ? 'true' : undefined}
						aria-describedby={errors.duration ? 'field-duration-error' : undefined}
					/>
				</FormField>
			</div>

			<FormField id="field-status" label="Status" error={errors.status}>
				<select
					id="field-status"
					class={inputClass}
					bind:value={values.status}
					aria-invalid={errors.status ? 'true' : undefined}
					aria-describedby={errors.status ? 'field-status-error' : undefined}
				>
					<option value="" disabled>Choose a status</option>
					{#each MOVIE_STATUSES as status (status)}
						<option value={status}>{HELPER.formatStatusLabel(status)}</option>
					{/each}
				</select>
			</FormField>

			<FormField
				id="field-description"
				label="Description"
				error={errors.description}
				hint="{values.description.length} / {DESCRIPTION_MAX_LENGTH}"
			>
				<textarea
					id="field-description"
					rows="5"
					class={inputClass}
					bind:value={values.description}
					aria-invalid={errors.description ? 'true' : undefined}
					aria-describedby={errors.description ? 'field-description-error' : undefined}></textarea>
			</FormField>

			<fieldset>
				<legend class="text-sm font-medium text-slate-700">Genres</legend>
				<div class="mt-2 flex flex-wrap gap-x-5 gap-y-2">
					{#each genres as genre (genre.id)}
						<label class="flex items-center gap-2 text-sm">
							<input type="checkbox" value={genre.id} bind:group={values.genreIds} />
							{genre.name}
						</label>
					{/each}
				</div>
			</fieldset>
		</div>
	</div>

	<div class="flex flex-wrap items-center gap-3">
		<button type="submit" class="btn btn-primary" disabled={busy}>
			{submitting ? 'Saving…' : submitLabel}
		</button>
		<a href={cancelHref} class="btn btn-secondary">Cancel</a>
		{#if uploading}
			<span class="text-sm text-slate-600">Wait for the artwork upload to finish.</span>
		{/if}
	</div>
</form>
