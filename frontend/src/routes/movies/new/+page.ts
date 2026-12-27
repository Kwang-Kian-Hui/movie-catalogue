import { fetchGenres } from '#lib/graphql/movies.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import { throwLoadError } from '#lib/graphql/load-error.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ fetch }) => {
	try {
		return { genres: await fetchGenres(fetch) };
	} catch (e) {
		if (e instanceof GraphQLError) throwLoadError(e, 'Not found');
		throw e;
	}
};
