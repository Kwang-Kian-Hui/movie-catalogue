import { GATEWAY_URL } from '$app/env/private';

export async function forwardToGateway(
	body: string,
	fetchFn: typeof fetch
): Promise<Response> {
	let upstream: Response;

	try {
		upstream = await fetchFn(GATEWAY_URL, {
			method: 'POST',
			headers: { 'content-type': 'application/json', accept: 'application/json' },
			body
		});
	} catch {
		return Response.json(
			{
				errors: [
					{
						message: 'API gateway is unreachable',
						extensions: { code: 'SERVICE_UNAVAILABLE' }
					}
				]
			},
			{ status: 502 }
		);
	}

	return new Response(await upstream.text(), {
		status: upstream.status,
		headers: { 'content-type': upstream.headers.get('content-type') ?? 'application/json' }
	});
}