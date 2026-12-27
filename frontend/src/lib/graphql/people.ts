import { gql } from '#lib/graphql/client.ts';
import { toPeopleQueryVariables, type PeopleListState } from '#lib/people-list.ts';
import type { PersonDetail, PersonPage } from '#lib/types/person.ts';

const PEOPLE_QUERY = `
	query People($page: Int!, $size: Int, $role: MovieCreditRole) {
		people(page: $page, size: $size, role: $role) {
			items { id name }
			pageInfo { page size totalItems totalPages }
		}
	}
`;

const PERSON_DETAIL_QUERY = `
	query PersonDetail($id: ID!) {
		person(id: $id) {
			id
			name
			description
			credits {
				role
				characterName
				movie { id title releaseDate }
			}
		}
	}
`;

export async function fetchPeople(
	state: PeopleListState,
	fetchFn: typeof fetch
): Promise<PersonPage> {
	const data = await gql<{ people: PersonPage }>(
		PEOPLE_QUERY,
		toPeopleQueryVariables(state),
		fetchFn
	);
	return data.people;
}

export async function fetchPersonDetail(
	id: string,
	fetchFn: typeof fetch
): Promise<PersonDetail | null> {
	const data = await gql<{ person: PersonDetail | null }>(PERSON_DETAIL_QUERY, { id }, fetchFn);
	return data.person;
}
