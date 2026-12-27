<script lang="ts">
	import { refreshAll } from '$app/navigation';
	import { HELPER, SEARCH_MIN_LENGTH } from '#lib/helper/helper.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();
</script>

<svelte:head>
	<title>{data.query ? `Search: ${data.query}` : 'Search'} · Movie Catalogue</title>
</svelte:head>

<h1 class="text-2xl font-bold tracking-tight">
	{#if data.query}Results for “{data.query}”{:else}Search{/if}
</h1>

{#if data.loadError}
	<div
		role="alert"
		class="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800"
	>
		<span>{data.loadError}</span>
		<button type="button" class="btn btn-secondary" onclick={() => refreshAll()}>Try again</button>
	</div>
{:else if !data.result}
	<p class="mt-4 text-slate-600">
		Type at least {SEARCH_MIN_LENGTH} characters in the search box to find movies and people.
	</p>
{:else if data.result.movies.length === 0 && data.result.people.length === 0}
	<p class="mt-4 rounded-lg border border-dashed border-slate-300 p-8 text-center text-slate-600">
		No movies or people match “{data.query}”.
	</p>
{:else}
	<div class="mt-6 grid gap-8 md:grid-cols-2">
		<section aria-labelledby="movies-heading">
			<h2 id="movies-heading" class="text-lg font-semibold">
				Movies ({data.result.movies.length})
			</h2>
			{#if data.result.movies.length === 0}
				<p class="mt-2 text-sm text-slate-600">No matching movies.</p>
			{:else}
				<ul class="mt-2 divide-y divide-slate-200 rounded-lg border border-slate-200">
					{#each data.result.movies as movie (movie.id)}
						<li>
							<a
								href="/movies/{movie.id}"
								class="flex items-baseline justify-between gap-3 px-3 py-2 hover:bg-slate-50"
							>
								<span>{movie.title}</span>
								<span class="shrink-0 text-sm text-slate-500">
									{HELPER.formatReleaseYear(movie.releaseDate)}
								</span>
							</a>
						</li>
					{/each}
				</ul>
			{/if}
		</section>

		<section aria-labelledby="people-heading">
			<h2 id="people-heading" class="text-lg font-semibold">
				People ({data.result.people.length})
			</h2>
			{#if data.result.people.length === 0}
				<p class="mt-2 text-sm text-slate-600">No matching people.</p>
			{:else}
				<ul class="mt-2 divide-y divide-slate-200 rounded-lg border border-slate-200">
					{#each data.result.people as person (person.id)}
						<li>
							<a href="/people/{person.id}" class="block px-3 py-2 hover:bg-slate-50">
								{person.name}
							</a>
						</li>
					{/each}
				</ul>
			{/if}
		</section>
	</div>
{/if}
