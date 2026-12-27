import { fetchAiringMovies } from '#lib/graphql/movies.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import type { MovieSummary } from '#lib/types/movie.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ fetch }) => {
	try {
		const airing = await fetchAiringMovies(fetch);
		return { airing, loadError: null as string | null };
	} catch (e) {
		if (e instanceof GraphQLError) {
			return { airing: [] as MovieSummary[], loadError: e.userMessage };
		}
		throw e;
	}
};
