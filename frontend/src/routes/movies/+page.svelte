<script lang="ts">
	import { goto } from '$app/navigation';
	import { navigating } from '$app/state';
	import MovieCard from '#lib/components/MovieCard.svelte';
	import Pagination from '#lib/components/Pagination.svelte';
	import {
		SORT_OPTIONS,
		STATUS_OPTIONS,
		toSearchParams,
		type MovieListState,
		type SortId
	} from '#lib/movie-list.ts';
	import type { MovieStatus } from '#lib/types/movie.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();

	const hasFilters = $derived(data.state.genreId !== null || data.state.status !== null);

	function hrefFor(changes: Partial<MovieListState>): string {
		const query = toSearchParams({ ...data.state, ...changes }).toString();
		return query ? `/movies?${query}` : '/movies';
	}

	function update(changes: Partial<MovieListState>) {
		goto(hrefFor({ page: 1, ...changes }), { reset: false });
	}

	const selectClasses = 'rounded-md border-slate-300 text-sm';
</script>

<svelte:head>
	<title>Movies · Movie Catalogue</title>
</svelte:head>

<div class="flex flex-wrap items-end justify-between gap-3">
	<div>
		<h1 class="text-2xl font-bold tracking-tight">Movies</h1>
		<p class="text-sm text-slate-500">{data.movies.pageInfo.totalItems} movies</p>
	</div>
	<a href="/movies/new" class="btn btn-primary">Add movie</a>

	<div class="flex flex-wrap gap-3">
		<div class="flex flex-col gap-1">
			<label for="genre" class="text-xs font-medium text-slate-600">Genre</label>
			<select
				id="genre"
				class={selectClasses}
				value={data.state.genreId ?? ''}
				onchange={(event) => update({ genreId: event.currentTarget.value || null })}
			>
				<option value="">All genres</option>
				{#each data.genres as genre (genre.id)}
					<option value={genre.id}>{genre.name}</option>
				{/each}
			</select>
		</div>

		<div class="flex flex-col gap-1">
			<label for="status" class="text-xs font-medium text-slate-600">Status</label>
			<select
				id="status"
				class={selectClasses}
				value={data.state.status ?? ''}
				onchange={(event) =>
					update({ status: (event.currentTarget.value || null) as MovieStatus | null })}
			>
				<option value="">Any status</option>
				{#each STATUS_OPTIONS as option (option.value)}
					<option value={option.value}>{option.label}</option>
				{/each}
			</select>
		</div>

		<div class="flex flex-col gap-1">
			<label for="sort" class="text-xs font-medium text-slate-600">Sort by</label>
			<select
				id="sort"
				class={selectClasses}
				value={data.state.sort}
				onchange={(event) => update({ sort: event.currentTarget.value as SortId })}
			>
				{#each SORT_OPTIONS as option (option.id)}
					<option value={option.id}>{option.label}</option>
				{/each}
			</select>
		</div>
	</div>
</div>

<div
	class="mt-6 transition-opacity {navigating.to ? 'opacity-50' : ''}"
	aria-busy={!!navigating.to}
>
	{#if data.movies.items.length === 0}
		<div class="rounded-lg border border-dashed border-slate-300 p-10 text-center text-slate-600">
			{#if data.movies.pageInfo.totalItems === 0}
				<p>No movies found{hasFilters ? ' for these filters' : ''}.</p>
				{#if hasFilters}
					<a href="/movies" class="btn btn-secondary mt-4">Clear filters</a>
				{/if}
			{:else}
				<p>That page doesn't exist.</p>
				<a href={hrefFor({ page: 1 })} class="btn btn-secondary mt-4">Go to the first page</a>
			{/if}
		</div>
	{:else}
		<ul class="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5">
			{#each data.movies.items as movie (movie.id)}
				<li><MovieCard {movie} /></li>
			{/each}
		</ul>

		<Pagination
			page={data.state.page}
			totalPages={data.movies.pageInfo.totalPages}
			hrefFor={(page) => hrefFor({ page })}
		/>
	{/if}
</div>
