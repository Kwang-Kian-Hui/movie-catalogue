import type { PersonDetail, PersonInput } from '#lib/types/person.ts';

export const PERSON_NAME_MAX_LENGTH = 255;
export const PERSON_DESCRIPTION_MAX_LENGTH = 2000;

export type PersonFormValues = {
	name: string;
	description: string;
};

export type PersonFormField = 'name' | 'description';
export type PersonFormErrors = Partial<Record<PersonFormField, string>>;

const FIELD_ORDER: PersonFormField[] = ['name', 'description'];

export const EMPTY_PERSON_FORM: PersonFormValues = { name: '', description: '' };

export function validatePersonForm(values: PersonFormValues): PersonFormErrors {
	const errors: PersonFormErrors = {};

	const name = values.name.trim();
	if (name === '') {
		errors.name = 'Name is required.';
	} else if (name.length > PERSON_NAME_MAX_LENGTH) {
		errors.name = `Name must be ${PERSON_NAME_MAX_LENGTH} characters or fewer.`;
	}

	if (values.description.trim().length > PERSON_DESCRIPTION_MAX_LENGTH) {
		errors.description = `Description must be ${PERSON_DESCRIPTION_MAX_LENGTH} characters or fewer.`;
	}

	return errors;
}

export function firstInvalidPersonField(errors: PersonFormErrors): PersonFormField | null {
	return FIELD_ORDER.find((field) => errors[field] !== undefined) ?? null;
}

export function toPersonInput(values: PersonFormValues): PersonInput {
	const description = values.description.trim();

	return { name: values.name.trim(), description: description === '' ? null : description };
}

export function toPersonFormValues(
	person: Pick<PersonDetail, 'name' | 'description'>
): PersonFormValues {
	return { name: person.name, description: person.description ?? '' };
}
