import { error } from '@sveltejs/kit';
import { fetchPersonDetail } from '#lib/graphql/people.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import { throwLoadError } from '#lib/graphql/load-error.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ params, fetch }) => {
	try {
		const person = await fetchPersonDetail(params.id, fetch);
		if (!person) error(404, 'Person not found');
		return { person };
	} catch (e) {
		if (e instanceof GraphQLError) throwLoadError(e, 'Person not found');
		throw e;
	}
};
