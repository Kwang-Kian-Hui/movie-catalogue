import { env } from '$env/dynamic/private';

const gatewayUrl = env.GATEWAY_URL ?? 'http://localhost:8080/graphql';

export async function forwardToGateway(
	body: string,
	fetchFn: typeof fetch,
): Promise<Response> {
	let upstream: Response;
	try {
		upstream = await fetchFn(gatewayUrl, {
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
