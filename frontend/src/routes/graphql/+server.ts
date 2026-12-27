import { forwardToGateway } from '#lib/server/gateway-proxy.ts';
import type { RequestHandler } from './$types';

export const POST: RequestHandler = async ({ request, fetch }) =>
	forwardToGateway(await request.text(), fetch);