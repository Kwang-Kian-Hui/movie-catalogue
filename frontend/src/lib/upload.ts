export type UploadFailureReason = 'cancelled' | 'network' | 'rejected';

export class UploadError extends Error {
	readonly reason: UploadFailureReason;

	constructor(reason: UploadFailureReason, message: string) {
		super(message);
		this.name = 'UploadError';
		this.reason = reason;
	}
}

export type UploadProgressEvent = { loaded: number; total: number; lengthComputable: boolean };

export type UploadRequest = {
	open(method: string, url: string): void;
	setRequestHeader(name: string, value: string): void;
	send(body: Blob): void;
	abort(): void;
	readonly status: number;
	upload: { onprogress: ((event: UploadProgressEvent) => void) | null };
	onload: (() => void) | null;
	onerror: (() => void) | null;
	onabort: (() => void) | null;
};

function createBrowserRequest(): UploadRequest {
	return new XMLHttpRequest() as unknown as UploadRequest;
}

export type UploadOptions = {
	url: string;
	file: Blob;
	contentType: string;
	onProgress: (percent: number) => void;
	signal?: AbortSignal;
	createRequest?: () => UploadRequest;
};

export function uploadWithProgress(options: UploadOptions): Promise<void> {
	const {
		url,
		file,
		contentType,
		onProgress,
		signal,
		createRequest = createBrowserRequest
	} = options;

	return new Promise<void>((resolve, reject) => {
		if (signal?.aborted) {
			reject(new UploadError('cancelled', 'Upload cancelled'));
			return;
		}

		const request = createRequest();
		request.open('PUT', url);
		request.setRequestHeader('Content-Type', contentType);

		request.upload.onprogress = (event) => {
			if (event.lengthComputable && event.total > 0) {
				onProgress(Math.round((event.loaded / event.total) * 100));
			}
		};

		request.onload = () => {
			if (request.status >= 200 && request.status < 300) {
				onProgress(100);
				resolve();
			} else {
				reject(
					new UploadError('rejected', `Storage rejected the upload (status ${request.status})`)
				);
			}
		};
		request.onerror = () => reject(new UploadError('network', 'Network error during upload'));
		request.onabort = () => reject(new UploadError('cancelled', 'Upload cancelled'));

		signal?.addEventListener('abort', () => request.abort(), { once: true });

		request.send(file);
	});
}
