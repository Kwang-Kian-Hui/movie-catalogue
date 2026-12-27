<script lang="ts">
	import { goto } from '$app/navigation';
	import { updateMovie } from '#lib/graphql/movies.ts';
	import MovieForm from '#lib/components/MovieForm.svelte';
	import { toFormValues } from '#lib/movie-form.ts';
	import type { MovieInput } from '#lib/types/movie.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();

	async function save(input: MovieInput) {
		await updateMovie(data.movie.id, input);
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
