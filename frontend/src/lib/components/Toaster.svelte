<script lang="ts">
	import { toasts } from '#lib/toast.svelte.ts';
</script>

<div
	class="pointer-events-none fixed inset-x-0 bottom-0 z-50 flex flex-col items-center gap-2 p-4 sm:items-end"
	aria-live="polite"
>
	{#each toasts.items as toast (toast.id)}
		<div
			class="pointer-events-auto flex w-full max-w-sm items-start justify-between gap-3 rounded-lg border p-3 text-sm shadow-lg {toast.kind ===
			'error'
				? 'border-red-200 bg-red-50 text-red-800'
				: 'border-emerald-200 bg-emerald-50 text-emerald-900'}"
		>
			<span>{toast.message}</span>
			<button
				type="button"
				class="font-medium"
				aria-label="Dismiss notification"
				onclick={() => toasts.dismiss(toast.id)}
			>
				✕
			</button>
		</div>
	{/each}
</div>
