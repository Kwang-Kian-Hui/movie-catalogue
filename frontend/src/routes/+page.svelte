<script lang="ts">
	import { refreshAll } from '$app/navigation';
	import MovieCarousel from '#lib/components/MovieCarousel.svelte';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();
</script>

<svelte:head>
	<title>Movie Catalogue</title>
</svelte:head>

<section class="py-8 text-center sm:py-12">
	<h1 class="text-3xl font-bold tracking-tight sm:text-4xl">Movie Catalogue</h1>
	<p class="mx-auto mt-2 max-w-xl text-slate-600">Browse movies, cast and creators.</p>
	<div class="mt-6 flex justify-center gap-3">
		<a href="/movies" class="btn btn-primary">Browse movies</a>
		<a href="/people" class="btn btn-secondary">Cast and creators</a>
	</div>
</section>

<section aria-labelledby="airing-heading" class="mt-6">
	<div class="mb-3 flex items-baseline justify-between">
		<h2 id="airing-heading" class="text-xl font-semibold">Airing now</h2>
		<a href="/movies?status=AIRING" class="text-sm font-medium text-brand-700 hover:underline">
			View all
		</a>
	</div>

	{#if data.loadError}
		<div
			role="alert"
			class="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800"
		>
			<span>{data.loadError}</span>
			<button type="button" class="btn btn-secondary" onclick={() => refreshAll()}>
				Try again
			</button>
		</div>
	{:else if data.airing.length === 0}
		<p class="rounded-lg border border-dashed border-slate-300 p-8 text-center text-slate-600">
			Nothing is airing right now.
		</p>
	{:else}
		<MovieCarousel movies={data.airing} label="Airing now" />
	{/if}
</section>
