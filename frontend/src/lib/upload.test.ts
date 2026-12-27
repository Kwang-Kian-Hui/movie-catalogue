import { describe, expect, it, vi } from 'vitest';
import { UploadError, uploadWithProgress, type UploadRequest } from './upload';

class FakeUploadRequest implements UploadRequest {
	method = '';
	url = '';
	headers: Record<string, string> = {};
	body: Blob | null = null;
	status = 0;
	aborted = false;
	upload: UploadRequest['upload'] = { onprogress: null };
	onload: (() => void) | null = null;
	onerror: (() => void) | null = null;
	onabort: (() => void) | null = null;

	open(method: string, url: string) {
		this.method = method;
		this.url = url;
	}
	setRequestHeader(name: string, value: string) {
		this.headers[name] = value;
	}
	send(body: Blob) {
		this.body = body;
	}
	abort() {
		this.aborted = true;
		this.onabort?.();
	}

	reportProgress(loaded: number, total: number, lengthComputable = true) {
		this.upload.onprogress?.({ loaded, total, lengthComputable });
	}
	respondWith(status: number) {
		this.status = status;
		this.onload?.();
	}
	failNetwork() {
		this.onerror?.();
	}
}

function startUpload(request: FakeUploadRequest, extra: { signal?: AbortSignal } = {}) {
	const onProgress = vi.fn();
	const file = new Blob(['image-bytes'], { type: 'image/png' });
	const promise = uploadWithProgress({
		url: 'http://storage.test/bucket/art-1?sig=abc',
		file,
		contentType: 'image/png',
		onProgress,
		createRequest: () => request,
		...extra
	});
	return { promise, onProgress, file };
}

describe('uploadWithProgress', () => {
	it('should PUT the file to the url with the signed content type', async () => {
		const request = new FakeUploadRequest();
		const { promise, file } = startUpload(request);

		request.respondWith(200);
		await promise;

		expect(request.method).toBe('PUT');
		expect(request.url).toBe('http://storage.test/bucket/art-1?sig=abc');
		expect(request.headers['Content-Type']).toBe('image/png');
		expect(request.body).toBe(file);
	});

	it('should report rounded progress percentages', async () => {
		const request = new FakeUploadRequest();
		const { promise, onProgress } = startUpload(request);

		request.reportProgress(1, 3);
		request.reportProgress(2, 3);
		request.respondWith(200);
		await promise;

		expect(onProgress.mock.calls.map(([percent]) => percent)).toEqual([33, 67, 100]);
	});

	it('should ignore progress events whose length is not computable', async () => {
		const request = new FakeUploadRequest();
		const { promise, onProgress } = startUpload(request);

		request.reportProgress(50, 0, false);
		request.respondWith(200);
		await promise;

		expect(onProgress.mock.calls.map(([percent]) => percent)).toEqual([100]);
	});

	it('should reject with reason rejected when storage returns an error status', async () => {
		const request = new FakeUploadRequest();
		const { promise } = startUpload(request);

		request.respondWith(403);

		await expect(promise).rejects.toMatchObject({ reason: 'rejected' });
	});

	it('should reject with reason network when the request fails', async () => {
		const request = new FakeUploadRequest();
		const { promise } = startUpload(request);

		request.failNetwork();

		await expect(promise).rejects.toMatchObject({ reason: 'network' });
	});

	it('should abort the request and reject as cancelled when the signal aborts', async () => {
		const request = new FakeUploadRequest();
		const controller = new AbortController();
		const { promise } = startUpload(request, { signal: controller.signal });

		controller.abort();

		await expect(promise).rejects.toMatchObject({ reason: 'cancelled' });
		expect(request.aborted).toBe(true);
	});

	it('should not start a request when the signal is already aborted', async () => {
		const createRequest = vi.fn();
		const controller = new AbortController();
		controller.abort();

		const promise = uploadWithProgress({
			url: 'http://storage.test/x',
			file: new Blob(['x']),
			contentType: 'image/png',
			onProgress: vi.fn(),
			signal: controller.signal,
			createRequest
		});

		await expect(promise).rejects.toBeInstanceOf(UploadError);
		expect(createRequest).not.toHaveBeenCalled();
	});
});
