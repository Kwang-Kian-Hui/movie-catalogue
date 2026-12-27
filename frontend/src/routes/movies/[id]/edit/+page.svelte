<script lang="ts">
	import { goto, refreshAll } from '$app/navigation';
	import { updateMovie } from '#lib/graphql/movies.ts';
	import CreditsManager from '#lib/components/CreditsManager.svelte';
	import MovieForm from '#lib/components/MovieForm.svelte';
	import { toFormValues } from '#lib/movie-form.ts';
	import { toasts } from '#lib/toast.svelte.ts';
	import type { MovieInput } from '#lib/types/movie.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();

	async function save(input: MovieInput) {
		await updateMovie(data.movie.id, input);
		toasts.success('Movie updated');
		await goto(`/movies/${data.movie.id}`);
	}
</script>

<svelte:head>
	<title>Edit {data.movie.title} · Movie Catalogue</title>
</svelte:head>

<h1 class="mb-6 text-2xl font-bold tracking-tight">Edit movie</h1>

<MovieForm
	initial={toFormValues(data.movie)}
	initialArtUrl={data.movie.artUrl}
	initialArtId={data.movie.movieArtId}
	genres={data.genres}
	submitLabel="Save changes"
	cancelHref="/movies/{data.movie.id}"
	onSubmit={save}
/>

<section aria-labelledby="credits-heading" class="mt-12 border-t border-slate-200 pt-8">
	<h2 id="credits-heading" class="text-xl font-semibold">Cast and crew</h2>
	<p class="mt-1 mb-4 text-sm text-slate-600">
		Changes here are saved immediately. They don't depend on the Save button above.
	</p>
	<CreditsManager movieId={data.movie.id} credits={data.movie.credits} onChanged={refreshAll} />
</section>
