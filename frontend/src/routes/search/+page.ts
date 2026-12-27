import { fetchSearchResults } from '#lib/graphql/search.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import { HELPER } from '#lib/helper/helper.ts';
import type { SearchResult } from '#lib/types/search.ts';
import type { PageLoad } from './$types';

const RESULTS_PER_GROUP = 20;

export const load: PageLoad = async ({ url, fetch }) => {
	const query = HELPER.normalizeSearchQuery(url.searchParams.get('q') ?? '');

	if (!HELPER.isSearchable(query)) {
		return { query, result: null as SearchResult | null, loadError: null as string | null };
	}

	try {
		const result = await fetchSearchResults(query, fetch, RESULTS_PER_GROUP);
		return { query, result: result as SearchResult | null, loadError: null as string | null };
	} catch (e) {
		if (e instanceof GraphQLError) {
			return {
				query,
				result: null as SearchResult | null,
				loadError: e.userMessage as string | null
			};
		}
		throw e;
	}
};
