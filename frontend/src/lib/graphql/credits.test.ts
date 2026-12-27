import { describe, expect, it, vi } from 'vitest';
import { addMovieCredit, deleteMovieCredit, updateMovieCredit } from './credits';

function respondWith(body: unknown) {
	return vi.fn().mockResolvedValue(Response.json(body));
}

describe('addMovieCredit', () => {
	it('should send the movie, person and details as separate variables', async () => {
		const fetchFn = respondWith({ data: { addMovieCredit: { id: 'c1' } } });
		const details = { role: 'ACTOR', characterName: 'Louise' };

		const result = await addMovieCredit('m1', 'p1', details, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({
			movieId: 'm1',
			personId: 'p1',
			role: 'ACTOR',
			characterName: 'Louise'
		});
		expect(result).toEqual({ id: 'c1' });
	});

	it('should send a null character name when there is none', async () => {
		const fetchFn = respondWith({ data: { addMovieCredit: { id: 'c1' } } });

		await addMovieCredit('m1', 'p1', { role: 'DIRECTOR', characterName: null }, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables.characterName).toBeNull();
	});

	it('should surface ALREADY_EXISTS from the gateway', async () => {
		const fetchFn = respondWith({
			errors: [{ message: 'dup', extensions: { code: 'ALREADY_EXISTS' } }]
		});

		await expect(
			addMovieCredit('m1', 'p1', { role: 'ACTOR', characterName: null }, fetchFn)
		).rejects.toMatchObject({ code: 'ALREADY_EXISTS' });
	});
});

describe('updateMovieCredit', () => {
	it('should send the credit id and details as separate variables', async () => {
		const fetchFn = respondWith({ data: { updateMovieCredit: { id: 'c1' } } });
		const details = { role: 'DIRECTOR', characterName: null };

		const result = await updateMovieCredit('c1', details, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'c1', role: 'DIRECTOR', characterName: null });
		expect(result).toEqual({ id: 'c1' });
	});

	it('should surface NOT_FOUND when the credit no longer exists', async () => {
		const fetchFn = respondWith({
			errors: [{ message: 'gone', extensions: { code: 'NOT_FOUND' } }]
		});

		await expect(
			updateMovieCredit('c1', { role: 'ACTOR', characterName: null }, fetchFn)
		).rejects.toMatchObject({ code: 'NOT_FOUND' });
	});
});

describe('deleteMovieCredit', () => {
	it('should send the credit id', async () => {
		const fetchFn = respondWith({ data: { deleteMovieCredit: 'c1' } });

		await deleteMovieCredit('c1', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'c1' });
	});

	it('should treat NOT_FOUND as already removed', async () => {
		const fetchFn = respondWith({
			errors: [{ message: 'gone', extensions: { code: 'NOT_FOUND' } }]
		});

		await expect(deleteMovieCredit('c1', fetchFn)).resolves.toBeUndefined();
	});

	it('should rethrow other gateway errors', async () => {
		const fetchFn = respondWith({
			errors: [{ message: 'down', extensions: { code: 'SERVICE_UNAVAILABLE' } }]
		});

		await expect(deleteMovieCredit('c1', fetchFn)).rejects.toMatchObject({
			code: 'SERVICE_UNAVAILABLE'
		});
	});
});
