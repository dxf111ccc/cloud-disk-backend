/**
 * API 封装
 */

const API = {
    baseURL: '',

    // 获取 token
    getToken() {
        return localStorage.getItem('token') || '';
    },

    // 设置 token
    setToken(token) {
        localStorage.setItem('token', token);
    },

    // 移除 token
    removeToken() {
        localStorage.removeItem('token');
    },

    // 通用请求方法
    async request(url, options = {}) {
        const defaultOptions = {
            headers: {
                'Content-Type': 'application/json',
            },
        };

        const token = this.getToken();
        if (token) {
            defaultOptions.headers['Authorization'] = 'Bearer ' + token;
        }

        const finalOptions = { ...defaultOptions, ...options };

        // 如果不是 FormData，合并 headers
        if (!(options.body instanceof FormData)) {
            finalOptions.headers = { ...defaultOptions.headers, ...(options.headers || {}) };
        } else {
            // FormData 不需要 Content-Type header
            delete finalOptions.headers['Content-Type'];
        }

        try {
            const response = await fetch(this.baseURL + url, finalOptions);
            const data = await response.json();

            if (data.code === 401) {
                this.removeToken();
                window.location.hash = '#/login';
                throw new Error(data.message || '未登录或登录已过期');
            }

            if (data.code !== 200) {
                throw new Error(data.message || '请求失败');
            }

            return data.data;
        } catch (error) {
            if (error.message === 'Failed to fetch') {
                throw new Error('网络连接失败，请检查网络');
            }
            throw error;
        }
    },

    // GET 请求
    async get(url, params = {}) {
        const queryString = new URLSearchParams(params).toString();
        const fullUrl = queryString ? url + '?' + queryString : url;
        return this.request(fullUrl, { method: 'GET' });
    },

    // POST 请求
    async post(url, data = {}) {
        return this.request(url, {
            method: 'POST',
            body: JSON.stringify(data),
        });
    },

    // PUT 请求
    async put(url, data = {}) {
        return this.request(url, {
            method: 'PUT',
            body: JSON.stringify(data),
        });
    },

    // DELETE 请求
    async delete(url) {
        return this.request(url, { method: 'DELETE' });
    },

    // ========== 用户相关 API ==========
    user: {
        login(username, password) {
            const formData = new FormData();
            formData.append('username', username);
            formData.append('password', password);
            return API.request('/api/user/login', {
                method: 'POST',
                body: formData,
            });
        },

        register(username, password, nickname) {
            const formData = new FormData();
            formData.append('username', username);
            formData.append('password', password);
            if (nickname) formData.append('nickname', nickname);
            return API.request('/api/user/register', {
                method: 'POST',
                body: formData,
            });
        },

        getInfo() {
            return API.get('/api/user/info');
        },
    },

    // ========== 文件相关 API ==========
    file: {
        list(parentId = 0) {
            return API.get('/api/file/list', { parentId });
        },

        createFolder(parentId, name) {
            const formData = new FormData();
            formData.append('parentId', parentId);
            formData.append('name', name);
            return API.request('/api/file/folder', {
                method: 'POST',
                body: formData,
            });
        },

        upload(parentId, file, onProgress) {
            return new Promise((resolve, reject) => {
                const xhr = new XMLHttpRequest();
                const formData = new FormData();
                formData.append('parentId', parentId);
                formData.append('file', file);

                xhr.open('POST', API.baseURL + '/api/file/upload');
                xhr.setRequestHeader('Authorization', 'Bearer ' + API.getToken());

                xhr.upload.onprogress = (e) => {
                    if (e.lengthComputable && onProgress) {
                        const percent = Math.round((e.loaded / e.total) * 100);
                        onProgress(percent);
                    }
                };

                xhr.onload = () => {
                    try {
                        const data = JSON.parse(xhr.responseText);
                        if (data.code === 200) {
                            resolve(data.data);
                        } else {
                            reject(new Error(data.message || '上传失败'));
                        }
                    } catch (e) {
                        reject(new Error('解析响应失败'));
                    }
                };

                xhr.onerror = () => {
                    reject(new Error('网络错误'));
                };

                xhr.send(formData);
            });
        },

        uploadChunk(uploadId, chunkIndex, file) {
            const formData = new FormData();
            formData.append('uploadId', uploadId);
            formData.append('chunkIndex', chunkIndex);
            formData.append('file', file);
            return API.request('/api/file/upload/chunk', {
                method: 'POST',
                body: formData,
            });
        },

        checkChunk(uploadId, chunkIndex) {
            return API.get('/api/file/upload/chunk/check', { uploadId, chunkIndex });
        },

        mergeChunks(parentId, uploadId, filename, totalChunks, totalSize) {
            const formData = new FormData();
            formData.append('parentId', parentId);
            formData.append('uploadId', uploadId);
            formData.append('filename', filename);
            formData.append('totalChunks', totalChunks);
            formData.append('totalSize', totalSize);
            return API.request('/api/file/upload/merge', {
                method: 'POST',
                body: formData,
            });
        },

        download(id) {
            const token = API.getToken();
            window.location.href = API.baseURL + '/api/file/' + id + '/download?token=' + token;
        },

        delete(id) {
            return API.delete('/api/file/' + id);
        },

        rename(id, newName) {
            const formData = new FormData();
            formData.append('newName', newName);
            return API.request('/api/file/' + id + '/rename', {
                method: 'PUT',
                body: formData,
            });
        },

        move(id, targetParentId) {
            const formData = new FormData();
            formData.append('targetParentId', targetParentId);
            return API.request('/api/file/' + id + '/move', {
                method: 'POST',
                body: formData,
            });
        },

        tree() {
            return API.get('/api/file/tree');
        },

        search(keyword) {
            return API.get('/api/file/search', { keyword });
        },

        getDetail(id) {
            return API.get('/api/file/' + id);
        },
    },

    // ========== 分享相关 API ==========
    share: {
        create(fileId, shareType, password, expireDays) {
            const formData = new FormData();
            formData.append('fileId', fileId);
            formData.append('shareType', shareType);
            if (password) formData.append('password', password);
            if (expireDays) formData.append('expireDays', expireDays);
            return API.request('/api/share/create', {
                method: 'POST',
                body: formData,
            });
        },

        getDetail(code) {
            return API.get('/api/share/' + code);
        },

        access(code, password) {
            const formData = new FormData();
            if (password) formData.append('password', password);
            return API.request('/api/share/' + code + '/access', {
                method: 'POST',
                body: formData,
            });
        },

        checkPassword(code, password) {
            const formData = new FormData();
            formData.append('password', password);
            return API.request('/api/share/' + code + '/check-password', {
                method: 'POST',
                body: formData,
            });
        },

        delete(id) {
            return API.delete('/api/share/' + id);
        },

        list() {
            return API.get('/api/share/list');
        },
    },
};
