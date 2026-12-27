<script lang="ts">
	import EmptyState from '#lib/components/EmptyState.svelte';
	import LoadErrorBanner from '#lib/components/LoadErrorBanner.svelte';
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
		<LoadErrorBanner message={data.loadError} />
	{:else if data.airing.length === 0}
		<EmptyState title="Nothing is airing right now." />
	{:else}
		<MovieCarousel movies={data.airing} label="Airing now" />
	{/if}
</section>
