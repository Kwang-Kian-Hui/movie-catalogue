import { gql } from '#lib/graphql/client.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';
import type { CreditDetails } from '#lib/credit-form.ts';

const ADD_CREDIT_MUTATION = `
	mutation AddMovieCredit(
		$movieId: ID!
		$personId: ID!
		$role: MovieCreditRole!
		$characterName: String
	) {
		addMovieCredit(
			movieId: $movieId
			personId: $personId
			role: $role
			characterName: $characterName
		) { id }
	}
`;

const UPDATE_CREDIT_MUTATION = `
	mutation UpdateMovieCredit(
		$id: ID!
		$role: MovieCreditRole!
		$characterName: String
	) {
		updateMovieCredit(id: $id, role: $role, characterName: $characterName) { id }
	}
`;

const DELETE_CREDIT_MUTATION = `
	mutation DeleteMovieCredit($id: ID!) {
		deleteMovieCredit(id: $id)
	}
`;

export async function addMovieCredit(
	movieId: string,
	personId: string,
	details: CreditDetails,
	fetchFn: typeof fetch = fetch
): Promise<{ id: string }> {
	const data = await gql<{ addMovieCredit: { id: string } }>(
		ADD_CREDIT_MUTATION,
		{ movieId, personId, ...details },
		fetchFn
	);
	return data.addMovieCredit;
}

export async function updateMovieCredit(
	id: string,
	details: CreditDetails,
	fetchFn: typeof fetch = fetch
): Promise<{ id: string }> {
	const data = await gql<{ updateMovieCredit: { id: string } }>(
		UPDATE_CREDIT_MUTATION,
		{ id, ...details },
		fetchFn
	);
	return data.updateMovieCredit;
}

export async function deleteMovieCredit(id: string, fetchFn: typeof fetch = fetch): Promise<void> {
	try {
		await gql<{ deleteMovieCredit: string }>(DELETE_CREDIT_MUTATION, { id }, fetchFn);
	} catch (e) {
		if (e instanceof GraphQLError && e.code === 'NOT_FOUND') return;
		throw e;
	}
}
