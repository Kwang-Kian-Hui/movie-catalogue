<script lang="ts">
	import type { Snippet } from 'svelte';

	type Props = {
		id: string;
		label: string;
		error?: string;
		hint?: string;
		children: Snippet;
	};

	let { id, label, error, hint, children }: Props = $props();
</script>

<div>
	<label for={id} class="block text-sm font-medium text-slate-700">{label}</label>
	<div class="mt-1">{@render children()}</div>
	{#if error}
		<p id="{id}-error" class="mt-1 text-sm text-red-700">{error}</p>
	{:else if hint}
		<p class="mt-1 text-xs text-slate-500">{hint}</p>
	{/if}
</div>
