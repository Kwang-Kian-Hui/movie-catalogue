import { describe, expect, it } from 'vitest';
import {
	DESCRIPTION_MAX_LENGTH,
	DURATION_MAX_MINUTES,
	TITLE_MAX_LENGTH,
	firstInvalidField,
	toFormValues,
	toMovieInput,
	validateMovieForm,
	type MovieFormValues
} from './movie-form';

const valid: MovieFormValues = {
	title: 'Arrival',
	description: 'A linguist is recruited to talk to aliens.',
	releaseDate: '2016-11-11',
	duration: '116',
	status: 'ENDED',
	genreIds: ['g1']
};

describe('validateMovieForm', () => {
	it('should return no errors for a valid form', () => {
		expect(validateMovieForm(valid)).toEqual({});
	});

	describe('title', () => {
		it.each(['', '   '])('should require a title (%j)', (title) => {
			expect(validateMovieForm({ ...valid, title }).title).toBe('Title is required.');
		});

		it('should accept a title exactly at the limit', () => {
			const title = 'a'.repeat(TITLE_MAX_LENGTH);

			expect(validateMovieForm({ ...valid, title }).title).toBeUndefined();
		});

		it('should reject a title one character over the limit', () => {
			const title = 'a'.repeat(TITLE_MAX_LENGTH + 1);

			expect(validateMovieForm({ ...valid, title }).title).toMatch(/or fewer/);
		});

		it('should not count surrounding spaces toward the limit', () => {
			const title = `   ${'a'.repeat(TITLE_MAX_LENGTH)}   `;

			expect(validateMovieForm({ ...valid, title }).title).toBeUndefined();
		});
	});

	describe('release date', () => {
		it('should require a date', () => {
			expect(validateMovieForm({ ...valid, releaseDate: '' }).releaseDate).toBe(
				'Release date is required.'
			);
		});

		it.each(['11/11/2016', '2016-1-1', 'tomorrow', '2016-13-01', '2026-02-30'])(
			'should reject the invalid date %s',
			(releaseDate) => {
				expect(validateMovieForm({ ...valid, releaseDate }).releaseDate).toBe(
					'Enter a valid date.'
				);
			}
		);

		it('should accept a leap day in a leap year', () => {
			expect(
				validateMovieForm({ ...valid, releaseDate: '2024-02-29' }).releaseDate
			).toBeUndefined();
		});

		it('should reject a leap day in a non-leap year', () => {
			expect(validateMovieForm({ ...valid, releaseDate: '2025-02-29' }).releaseDate).toBe(
				'Enter a valid date.'
			);
		});
	});

	describe('duration', () => {
		it.each(['', '   '])('should require a duration (%j)', (duration) => {
			expect(validateMovieForm({ ...valid, duration }).duration).toBe('Duration is required.');
		});

		it.each(['0', '-5', '90.5', 'abc', '1e3', '12 min', String(DURATION_MAX_MINUTES + 1)])(
			'should reject the duration %s',
			(duration) => {
				expect(validateMovieForm({ ...valid, duration }).duration).toMatch(/whole number/);
			}
		);

		it.each(['1', String(DURATION_MAX_MINUTES), ' 90 '])(
			'should accept the duration %j',
			(duration) => {
				expect(validateMovieForm({ ...valid, duration }).duration).toBeUndefined();
			}
		);
	});

	describe('status', () => {
		it.each(['', 'NOT_A_STATUS'])('should reject the status %j', (status) => {
			expect(validateMovieForm({ ...valid, status }).status).toBe('Choose a status.');
		});
	});

	describe('description', () => {
		it('should allow an empty description', () => {
			expect(validateMovieForm({ ...valid, description: '' }).description).toBeUndefined();
		});

		it('should accept a description exactly at the limit', () => {
			const description = 'a'.repeat(DESCRIPTION_MAX_LENGTH);

			expect(validateMovieForm({ ...valid, description }).description).toBeUndefined();
		});

		it('should reject a description over the limit', () => {
			const description = 'a'.repeat(DESCRIPTION_MAX_LENGTH + 1);

			expect(validateMovieForm({ ...valid, description }).description).toMatch(/or fewer/);
		});
	});

	it('should report every invalid field at once', () => {
		const errors = validateMovieForm({
			title: '',
			description: '',
			releaseDate: '',
			duration: '',
			status: '',
			genreIds: []
		});

		expect(Object.keys(errors).sort()).toEqual(['duration', 'releaseDate', 'status', 'title']);
	});
});

describe('firstInvalidField', () => {
	it('should return null when there are no errors', () => {
		expect(firstInvalidField({})).toBeNull();
	});

	it('should return the first field in form order, not insertion order', () => {
		expect(firstInvalidField({ description: 'x', status: 'x', title: 'x' })).toBe('title');
	});
});

describe('toMovieInput', () => {
	it('should trim the title and convert the duration to a number', () => {
		const input = toMovieInput({ ...valid, title: '  Arrival  ', duration: ' 116 ' }, 'art-1');

		expect(input.title).toBe('Arrival');
		expect(input.duration).toBe(116);
	});

	it('should send a blank description as null', () => {
		expect(toMovieInput({ ...valid, description: '   ' }, null).description).toBeNull();
	});

	it('should trim a non-blank description', () => {
		expect(toMovieInput({ ...valid, description: ' Hello ' }, null).description).toBe('Hello');
	});

	it('should pass through the artwork id, genres, date and status', () => {
		expect(toMovieInput(valid, 'art-9')).toMatchObject({
			movieArtId: 'art-9',
			genreIds: ['g1'],
			releaseDate: '2016-11-11',
			status: 'ENDED'
		});
	});

	it('should send a null artwork id when the artwork was removed', () => {
		expect(toMovieInput(valid, null).movieArtId).toBeNull();
	});
});

describe('toFormValues', () => {
	const movie = {
		title: 'Arrival',
		description: null,
		releaseDate: '2016-11-11T00:00:00Z',
		duration: 116,
		status: 'ENDED' as const,
		genres: [
			{ id: 'g1', name: 'Sci-Fi' },
			{ id: 'g2', name: 'Drama' }
		]
	};

	it('should turn a null description into an empty string', () => {
		expect(toFormValues(movie).description).toBe('');
	});

	it('should keep only the date part of the release date', () => {
		expect(toFormValues(movie).releaseDate).toBe('2016-11-11');
	});

	it('should turn a null release date into an empty string', () => {
		expect(toFormValues({ ...movie, releaseDate: null }).releaseDate).toBe('');
	});

	it('should convert the duration to a string and genres to ids', () => {
		const values = toFormValues(movie);

		expect(values.duration).toBe('116');
		expect(values.genreIds).toEqual(['g1', 'g2']);
	});

	it('should round trip through validation', () => {
		expect(validateMovieForm(toFormValues(movie))).toEqual({});
	});
});
