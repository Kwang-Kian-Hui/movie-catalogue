import { PEOPLE_ROLES } from '#lib/people-list.ts';
import type { MovieCredit } from '#lib/types/movie.ts';

export const CHARACTER_NAME_MAX_LENGTH = 255;
export const CHARACTER_ROLE = 'ACTOR';

export type CreditFormValues = {
	personId: string;
	role: string;
	characterName: string;
};

export type CreditFormField = 'personId' | 'role' | 'characterName';
export type CreditFormErrors = Partial<Record<CreditFormField, string>>;

export type CreditDetails = {
	role: string;
	characterName: string | null;
};

export function findDuplicateCredit(
	credits: MovieCredit[],
	personId: string,
	role: string,
	ignoreCreditId?: string
): MovieCredit | undefined {
	return credits.find(
		(credit) =>
			credit.id !== ignoreCreditId && credit.person.id === personId && credit.role === role
	);
}

export function validateCreditForm(
	values: CreditFormValues,
	existingCredits: MovieCredit[],
	ignoreCreditId?: string
): CreditFormErrors {
	const errors: CreditFormErrors = {};

	if (values.personId === '') {
		errors.personId = 'Choose a person.';
	}

	if (!(PEOPLE_ROLES as readonly string[]).includes(values.role)) {
		errors.role = 'Choose a role.';
	} else if (
		values.personId !== '' &&
		findDuplicateCredit(existingCredits, values.personId, values.role, ignoreCreditId)
	) {
		errors.role = 'This person already has this role on the movie.';
	}

	if (values.characterName.trim().length > CHARACTER_NAME_MAX_LENGTH) {
		errors.characterName = `Character name must be ${CHARACTER_NAME_MAX_LENGTH} characters or fewer.`;
	}

	return errors;
}

export function toCreditDetails(values: CreditFormValues): CreditDetails {
	const characterName = values.characterName.trim();

	return {
		role: values.role,
		characterName: values.role === CHARACTER_ROLE && characterName !== '' ? characterName : null
	};
}
