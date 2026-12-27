import { error } from '@sveltejs/kit';
import { fetchMovieDetail } from '#lib/graphql/movies.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import type { PageLoad } from './$types';

const NOT_FOUND_CODES = ['NOT_FOUND', 'INVALID_INPUT'];

function isNotFound(e: GraphQLError): boolean {
	return e.code !== undefined && NOT_FOUND_CODES.includes(e.code);
}

export const load: PageLoad = async ({ params, fetch }) => {
	try {
		const movie = await fetchMovieDetail(params.id, fetch);
		if (!movie) error(404, 'Movie not found');
		return { movie };
	} catch (e) {
		if (e instanceof GraphQLError) {
			if (isNotFound(e)) error(404, 'Movie not found');
			error(503, e.userMessage);
		}
		throw e;
	}
};
