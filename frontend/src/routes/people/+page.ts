import { error } from '@sveltejs/kit';
import { fetchPeople } from '#lib/graphql/people.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import { parsePeopleListState } from '#lib/people-list.ts';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ url, fetch }) => {
	const listState = parsePeopleListState(url.searchParams);

	try {
		const people = await fetchPeople(listState, fetch);
		return { listState, people };
	} catch (e) {
		if (e instanceof GraphQLError) error(503, e.userMessage);
		throw e;
	}
};
