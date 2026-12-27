import { describe, expect, it } from 'vitest';
import {
	PERSON_DESCRIPTION_MAX_LENGTH,
	PERSON_NAME_MAX_LENGTH,
	firstInvalidPersonField,
	toPersonFormValues,
	toPersonInput,
	validatePersonForm
} from './person-form';

describe('validatePersonForm', () => {
	it('should accept a valid person', () => {
		expect(validatePersonForm({ name: 'Amy Adams', description: 'Actor.' })).toEqual({});
	});

	it('should allow an empty description', () => {
		expect(validatePersonForm({ name: 'Amy Adams', description: '' })).toEqual({});
	});

	it.each(['', '   '])('should require a name (%j)', (name) => {
		expect(validatePersonForm({ name, description: '' }).name).toBe('Name is required.');
	});

	it('should accept a name exactly at the limit', () => {
		const name = 'a'.repeat(PERSON_NAME_MAX_LENGTH);

		expect(validatePersonForm({ name, description: '' }).name).toBeUndefined();
	});

	it('should reject a name over the limit', () => {
		const name = 'a'.repeat(PERSON_NAME_MAX_LENGTH + 1);

		expect(validatePersonForm({ name, description: '' }).name).toMatch(/or fewer/);
	});

	it('should not count surrounding spaces in the name length', () => {
		const name = `  ${'a'.repeat(PERSON_NAME_MAX_LENGTH)}  `;

		expect(validatePersonForm({ name, description: '' }).name).toBeUndefined();
	});

	it('should accept a description exactly at the limit', () => {
		const description = 'a'.repeat(PERSON_DESCRIPTION_MAX_LENGTH);

		expect(validatePersonForm({ name: 'Amy', description }).description).toBeUndefined();
	});

	it('should reject a description over the limit', () => {
		const description = 'a'.repeat(PERSON_DESCRIPTION_MAX_LENGTH + 1);

		expect(validatePersonForm({ name: 'Amy', description }).description).toMatch(/or fewer/);
	});

	it('should report both problems at once', () => {
		const errors = validatePersonForm({ name: '', description: 'a'.repeat(PERSON_DESCRIPTION_MAX_LENGTH + 1) });

		expect(Object.keys(errors).sort()).toEqual(['description', 'name']);
	});
});

describe('firstInvalidPersonField', () => {
	it('should return null when there are no errors', () => {
		expect(firstInvalidPersonField({})).toBeNull();
	});

	it('should return the name before the description', () => {
		expect(firstInvalidPersonField({ description: 'x', name: 'x' })).toBe('name');
	});
});

describe('toPersonInput', () => {
	it('should trim the name and description', () => {
		expect(toPersonInput({ name: '  Amy Adams ', description: ' Actor. ' })).toEqual({
			name: 'Amy Adams',
			description: 'Actor.'
		});
	});

	it('should send a blank description as null', () => {
		expect(toPersonInput({ name: 'Amy', description: '   ' }).description).toBeNull();
	});
});

describe('toPersonFormValues', () => {
	it('should turn a null description into an empty string', () => {
		expect(toPersonFormValues({ name: 'Amy', description: null })).toEqual({ name: 'Amy', description: '' });
	});

	it('should keep an existing description', () => {
		expect(toPersonFormValues({ name: 'Amy', description: 'Actor.' }).description).toBe('Actor.');
	});

	it('should round trip through validation', () => {
		expect(validatePersonForm(toPersonFormValues({ name: 'Amy', description: null }))).toEqual({});
	});
});
