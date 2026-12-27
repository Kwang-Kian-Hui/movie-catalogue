import { gql } from '#lib/graphql/client.ts';
import { toPeopleQueryVariables, type PeopleListState } from '#lib/people-list.ts';
import type { PersonDetail, PersonInput, PersonPage } from '#lib/types/person.ts';
import { GraphQLError } from './errors';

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

const CREATE_PERSON_MUTATION = `
	mutation CreatePerson($input: PersonInput!) {
		createPerson(input: $input) { id }
	}
`;

const UPDATE_PERSON_MUTATION = `
	mutation UpdatePerson($id: ID!, $input: PersonInput!) {
		updatePerson(id: $id, input: $input) { id }
	}
`;

const DELETE_PERSON_MUTATION = `
	mutation DeletePerson($id: ID!) {
		deletePerson(id: $id)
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

export async function createPerson(
	input: PersonInput,
	fetchFn: typeof fetch = fetch
): Promise<{ id: string }> {
	const data = await gql<{ createPerson: { id: string } }>(
		CREATE_PERSON_MUTATION,
		{ input },
		fetchFn
	);
	return data.createPerson;
}

export async function updatePerson(
	id: string,
	input: PersonInput,
	fetchFn: typeof fetch = fetch
): Promise<{ id: string }> {
	const data = await gql<{ updatePerson: { id: string } }>(
		UPDATE_PERSON_MUTATION,
		{ id, input },
		fetchFn
	);
	return data.updatePerson;
}

export async function deletePerson(id: string, fetchFn: typeof fetch = fetch): Promise<void> {
	try {
		await gql<{ deletePerson: string }>(DELETE_PERSON_MUTATION, { id }, fetchFn);
	} catch (e) {
		if (e instanceof GraphQLError && e.code === 'NOT_FOUND') return;
		throw e;
	}
}
