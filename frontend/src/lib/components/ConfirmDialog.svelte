<script lang="ts">
	type Props = {
		open: boolean;
		title: string;
		message: string;
		confirmLabel: string;
		pending?: boolean;
		pendingLabel?: string;
		error?: string | null;
		onConfirm: () => void;
		onCancel: () => void;
	};

	let {
		open,
		title,
		message,
		confirmLabel,
		pending = false,
		pendingLabel = 'Deleting',
		error = null,
		onConfirm,
		onCancel
	}: Props = $props();

	const id = $props.id();

	let dialog: HTMLDialogElement | undefined = $state();

	$effect(() => {
		if (!dialog) return;

		if (open && !dialog.open) dialog.showModal();
		if (!open && dialog.open) dialog.close();
	});

	function handleCancel(event: Event) {
		event.preventDefault();
		if (!pending) onCancel();
	}
</script>

<dialog
	bind:this={dialog}
	oncancel={handleCancel}
	aria-labelledby="{id}-title"
	aria-describedby="{id}-message"
	class="m-auto w-[calc(100%-2rem)] max-w-md rounded-lg p-6 shadow-xl backdrop:bg-black/40"
>
	<h2 id="{id}-title" class="text-lg font-semibold">{title}</h2>
	<p id="{id}-message" class="mt-2 text-sm text-slate-700">{message}</p>

	{#if error}
		<p role="alert" class="mt-3 rounded-md bg-red-50 p-3 text-sm text-red-800">{error}</p>
	{/if}

	<div class="mt-6 flex justify-end gap-3">
		<button type="button" class="btn btn-secondary" disabled={pending} onclick={onCancel}>
			Cancel
		</button>
		<button type="button" class="btn btn-danger" disabled={pending} onclick={onConfirm}>
			{pending ? pendingLabel : confirmLabel}
		</button>
	</div>
</dialog>
