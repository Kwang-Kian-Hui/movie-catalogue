import { gql } from '#lib/graphql/client.ts';
import type { SearchResult } from '#lib/types/search.ts';

const SEARCH_QUERY = `
	query Search($query: String!, $limit: Int) {
		search(query: $query, limit: $limit) {
			movies { id title releaseDate }
			people { id name }
		}
	}
`;

export async function fetchSearchResults(
	query: string,
	fetchFn: typeof fetch,
	limit = 5
): Promise<SearchResult> {
	const data = await gql<{ search: SearchResult }>(SEARCH_QUERY, { query, limit }, fetchFn);
	return data.search;
}
