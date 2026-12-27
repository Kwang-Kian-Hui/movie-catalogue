<script lang="ts">
	import { HELPER } from '#lib/helper/helper.ts';

	let {
		page,
		totalPages,
		hrefFor
	}: { page: number; totalPages: number; hrefFor: (page: number) => string } = $props();

	const items = $derived(HELPER.buildPaginationItems(page, totalPages));
</script>

{#if totalPages > 1}
	<nav aria-label="Pagination" class="mt-8 flex flex-wrap items-center justify-center gap-1">
		{#if page > 1}
			<a href={hrefFor(page - 1)} rel="prev" class="btn btn-secondary">Previous</a>
		{/if}

		{#each items as item, index (index)}
			{#if item === 'gap'}
				<span class="px-2 text-slate-400" aria-hidden="true">…</span>
			{:else}
				<a
					href={hrefFor(item)}
					aria-current={item === page ? 'page' : undefined}
					class="btn {item === page ? 'btn-primary' : 'btn-secondary'}"
				>
					{item}
				</a>
			{/if}
		{/each}

		{#if page < totalPages}
			<a href={hrefFor(page + 1)} rel="next" class="btn btn-secondary">Next</a>
		{/if}
	</nav>
{/if}
