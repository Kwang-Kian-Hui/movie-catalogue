import { error } from '@sveltejs/kit';
import { fetchGenres, fetchMovieDetail } from '#lib/graphql/movies.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import { throwLoadError } from '#lib/graphql/load-error.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ params, fetch }) => {
	try {
		const [movie, genres] = await Promise.all([
			fetchMovieDetail(params.id, fetch),
			fetchGenres(fetch)
		]);
		if (!movie) error(404, 'Movie not found');
		return { movie, genres };
	} catch (e) {
		if (e instanceof GraphQLError) throwLoadError(e, 'Movie not found');
		throw e;
	}
};
