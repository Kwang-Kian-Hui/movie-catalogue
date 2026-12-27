import { error } from '@sveltejs/kit';
import { fetchPersonDetail } from '#lib/graphql/people.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import type { PageLoad } from './$types';

const NOT_FOUND_CODES = ['NOT_FOUND', 'INVALID_INPUT'];

function isNotFound(e: GraphQLError): boolean {
	return e.code !== undefined && NOT_FOUND_CODES.includes(e.code);
}

export const load: PageLoad = async ({ params, fetch }) => {
	try {
		const person = await fetchPersonDetail(params.id, fetch);
		if (!person) error(404, 'Person not found');
		return { person };
	} catch (e) {
		if (e instanceof GraphQLError) {
			if (isNotFound(e)) error(404, 'Person not found');
			error(503, e.userMessage);
		}
		throw e;
	}
};
