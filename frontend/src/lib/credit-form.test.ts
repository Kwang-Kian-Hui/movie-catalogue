import { describe, expect, it } from 'vitest';
import {
	CHARACTER_NAME_MAX_LENGTH,
	findDuplicateCredit,
	toCreditDetails,
	validateCreditForm
} from './credit-form';
import type { MovieCredit } from '#lib/types/movie.ts';

function creditOf(id: string, personId: string, role: string): MovieCredit {
	return { id, role, characterName: null, person: { id: personId, name: `Person ${personId}` } };
}

const existing = [creditOf('c1', 'p1', 'ACTOR'), creditOf('c2', 'p1', 'DIRECTOR')];

describe('validateCreditForm', () => {
	it('should accept a valid new credit', () => {
		const values = { personId: 'p2', role: 'ACTOR', characterName: 'Louise' };

		expect(validateCreditForm(values, existing)).toEqual({});
	});

	it('should require a person', () => {
		const values = { personId: '', role: 'ACTOR', characterName: '' };

		expect(validateCreditForm(values, existing).personId).toBe('Choose a person.');
	});

	it('should reject an unknown role', () => {
		const values = { personId: 'p2', role: 'JANITOR', characterName: '' };

		expect(validateCreditForm(values, existing).role).toBe('Choose a role.');
	});

	it('should reject the same person with the same role twice', () => {
		const values = { personId: 'p1', role: 'ACTOR', characterName: '' };

		expect(validateCreditForm(values, existing).role).toMatch(/already has this role/);
	});

	it('should allow the same person with a different role', () => {
		const values = { personId: 'p1', role: 'WRITER', characterName: '' };

		expect(validateCreditForm(values, existing)).toEqual({});
	});

	it('should not count the credit being edited as its own duplicate', () => {
		const values = { personId: 'p1', role: 'ACTOR', characterName: 'New name' };

		expect(validateCreditForm(values, existing, 'c1')).toEqual({});
	});

	it('should still reject editing a credit into another existing credit', () => {
		const values = { personId: 'p1', role: 'DIRECTOR', characterName: '' };

		expect(validateCreditForm(values, existing, 'c1').role).toMatch(/already has this role/);
	});

	it('should accept a character name exactly at the limit', () => {
		const characterName = 'a'.repeat(CHARACTER_NAME_MAX_LENGTH);
		const values = { personId: 'p2', role: 'ACTOR', characterName };

		expect(validateCreditForm(values, existing).characterName).toBeUndefined();
	});

	it('should reject a character name over the limit', () => {
		const characterName = 'a'.repeat(CHARACTER_NAME_MAX_LENGTH + 1);
		const values = { personId: 'p2', role: 'ACTOR', characterName };

		expect(validateCreditForm(values, existing).characterName).toMatch(/or fewer/);
	});
});

describe('findDuplicateCredit', () => {
	it('should return the matching credit', () => {
		expect(findDuplicateCredit(existing, 'p1', 'DIRECTOR')?.id).toBe('c2');
	});

	it('should return undefined when nothing matches', () => {
		expect(findDuplicateCredit(existing, 'p9', 'ACTOR')).toBeUndefined();
	});

	it('should return undefined for an empty list', () => {
		expect(findDuplicateCredit([], 'p1', 'ACTOR')).toBeUndefined();
	});
});

describe('toCreditDetails', () => {
	it('should keep a trimmed character name for an actor', () => {
		const values = { personId: 'p1', role: 'ACTOR', characterName: '  Louise Banks ' };

		expect(toCreditDetails(values)).toEqual({ role: 'ACTOR', characterName: 'Louise Banks' });
	});

	it('should send null for a blank character name', () => {
		const values = { personId: 'p1', role: 'ACTOR', characterName: '   ' };

		expect(toCreditDetails(values).characterName).toBeNull();
	});

	it('should drop the character name for non-actor roles', () => {
		const values = { personId: 'p1', role: 'DIRECTOR', characterName: 'Ignored' };

		expect(toCreditDetails(values)).toEqual({ role: 'DIRECTOR', characterName: null });
	});
});
