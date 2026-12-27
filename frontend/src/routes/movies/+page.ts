import { error } from '@sveltejs/kit';
import { fetchGenres, fetchMovies } from '#lib/graphql/movies.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import { parseMovieListState } from '#lib/movie-list.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ fetch, url }) => {
	try {
		const genres = await fetchGenres(fetch);

		const parsed = parseMovieListState(url.searchParams);
		const known = genres.some((genre) => genre.id === parsed.genreId);
		const state = { ...parsed, genreId: known ? parsed.genreId : null };

		const movies = await fetchMovies(state, fetch);

		return { genres, state, movies };
	} catch (e) {
		if (e instanceof GraphQLError) {
			error(503, e.userMessage);
		}
		throw e;
	}
};