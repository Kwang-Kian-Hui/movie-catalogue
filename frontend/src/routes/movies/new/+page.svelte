<script lang="ts">
	import { goto } from '$app/navigation';
	import { createMovie } from '#lib/graphql/movies.ts';
	import MovieForm from '#lib/components/MovieForm.svelte';
	import { EMPTY_MOVIE_FORM } from '#lib/movie-form.ts';
	import { toasts } from '#lib/toast.svelte.ts';
	import type { MovieInput } from '#lib/types/movie.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();

	async function save(input: MovieInput) {
		const created = await createMovie(input);
		toasts.success('Movie added');
		await goto(`/movies/${created.id}`);
	}
</script>

<svelte:head>
	<title>Add movie · Movie Catalogue</title>
</svelte:head>

<h1 class="mb-2 text-2xl font-bold tracking-tight">Add movie</h1>
<p class="mb-6 text-sm text-slate-600">You can add cast and crew after the movie is saved.</p>

<MovieForm
	initial={EMPTY_MOVIE_FORM}
	genres={data.genres}
	submitLabel="Add movie"
	cancelHref="/movies"
	onSubmit={save}
/>
