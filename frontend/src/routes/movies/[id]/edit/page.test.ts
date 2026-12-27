import { describe, expect, it } from 'vitest';
import { gatewayFailingWith, gatewayUnreachable, gatewayWith } from '#lib/tests/gateway.ts';
import { load } from './+page';

const genres = [{ id: 'g1', name: 'Sci-Fi' }];
const movie = { id: 'm1', title: 'Arrival', movieArtId: 'art-1', credits: [] };

function fakeGateway(movieResult: unknown) {
	return gatewayWith(({ variables }) =>
		'id' in variables ? { data: { movie: movieResult } } : { data: { genres } }
	);
}

const event = (fetchFn: unknown) => ({ fetch: fetchFn, params: { id: 'm1' } }) as never;

describe('edit movie load', () => {
	it('should return the movie and the genres', async () => {
		expect(await load(event(fakeGateway(movie)))).toEqual({ movie, genres });
	});

	it('should respond 404 when the movie does not exist', async () => {
		await expect(load(event(fakeGateway(null)))).rejects.toMatchObject({ status: 404 });
	});

	it('should respond 404 when the gateway reports NOT_FOUND', async () => {
		const fetchFn = gatewayFailingWith('NOT_FOUND');

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 404 });
	});

	it('should respond 503 for other gateway errors', async () => {
		const fetchFn = gatewayFailingWith('SERVICE_UNAVAILABLE');

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 503 });
	});

	it('should respond 503 when the gateway is unreachable', async () => {
		await expect(load(event(gatewayUnreachable()))).rejects.toMatchObject({ status: 503 });
	});
});
