import { gql } from '#lib/graphql/client.ts';
import type { MovieArtUpload } from '#lib/types/media.ts';

const CREATE_UPLOAD_URL_MUTATION = `
	mutation CreateMovieArtUploadUrl($contentType: String!) {
		createMovieArtUploadUrl(contentType: $contentType) {
			movieArtId
			uploadUrl
		}
	}
`;

export async function requestArtworkUpload(
	contentType: string,
	fetchFn: typeof fetch = fetch
): Promise<MovieArtUpload> {
	const data = await gql<{ createMovieArtUploadUrl: MovieArtUpload }>(
		CREATE_UPLOAD_URL_MUTATION,
		{ contentType },
		fetchFn
	);
	return data.createMovieArtUploadUrl;
}
