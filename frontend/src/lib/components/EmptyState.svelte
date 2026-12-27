<script lang="ts">
	type Props = {
		title: string;
		description?: string;
		actionHref?: string;
		actionLabel?: string;
	};

	let { title, description, actionHref, actionLabel }: Props = $props();
</script>

<div class="rounded-lg border border-dashed border-slate-300 p-8 text-center">
	<p class="font-medium text-slate-800">{title}</p>
	{#if description}
		<p class="mt-1 text-sm text-slate-600">{description}</p>
	{/if}
	{#if actionHref && actionLabel}
		<a href={actionHref} class="btn btn-secondary mt-4 inline-flex">{actionLabel}</a>
	{/if}
</div>
