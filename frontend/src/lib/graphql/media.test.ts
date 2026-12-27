import { describe, expect, it, vi } from 'vitest';
import { requestArtworkUpload } from './media';

describe('requestArtworkUpload', () => {
	it('should send the content type and return the upload details', async () => {
		const upload = { movieArtId: 'art-1', uploadUrl: 'http://storage.test/art-1?sig=abc' };
		const fetchFn = vi
			.fn()
			.mockResolvedValue(Response.json({ data: { createMovieArtUploadUrl: upload } }));

		const result = await requestArtworkUpload('image/png', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ contentType: 'image/png' });
		expect(result).toEqual(upload);
	});

	it('should throw a GraphQLError when the content type is rejected', async () => {
		const body = { errors: [{ message: 'bad type', extensions: { code: 'INVALID_INPUT' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(requestArtworkUpload('text/plain', fetchFn)).rejects.toMatchObject({
			code: 'INVALID_INPUT'
		});
	});
});
