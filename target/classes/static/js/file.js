/**
 * 文件管理模块
 */

const FileManager = {
    currentFolderId: 0,
    currentFiles: [],
    folderTree: [],
    breadcrumbPath: [],
    moveTargetId: 0,
    CHUNK_SIZE: 5 * 1024 * 1024, // 5MB 分片

    // 初始化
    init() {
        this.bindEvents();
    },

    // 绑定事件
    bindEvents() {
        // 新建文件夹按钮
        document.getElementById('new-folder-btn').addEventListener('click', () => {
            document.getElementById('new-folder-name').value = '';
            openModal('new-folder-modal');
        });

        document.getElementById('create-folder-confirm').addEventListener('click', () => {
            this.createFolder();
        });

        // 上传按钮
        document.getElementById('upload-btn').addEventListener('click', () => {
            document.getElementById('file-input').click();
        });

        document.getElementById('file-input').addEventListener('change', (e) => {
            this.handleFileUpload(e.target.files);
            e.target.value = ''; // 重置input，允许重复上传同名文件
        });

        // 搜索
        document.getElementById('search-btn').addEventListener('click', () => {
            this.handleSearch();
        });

        document.getElementById('search-input').addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                this.handleSearch();
            }
        });

        // 视图切换
        document.getElementById('view-mode').addEventListener('change', (e) => {
            this.switchViewMode(e.target.value);
        });

        // 重命名确认
        document.getElementById('rename-confirm').addEventListener('click', () => {
            this.confirmRename();
        });

        // 移动确认
        document.getElementById('move-confirm').addEventListener('click', () => {
            this.confirmMove();
        });

        // 分享类型切换
        document.getElementById('share-type').addEventListener('change', (e) => {
            const passwordGroup = document.getElementById('share-password-group');
            if (e.target.value === 'PRIVATE') {
                passwordGroup.style.display = 'block';
            } else {
                passwordGroup.style.display = 'none';
            }
        });

        // 创建分享确认
        document.getElementById('create-share-confirm').addEventListener('click', () => {
            this.createShare();
        });
    },

    // 加载文件列表
    async loadFiles(parentId) {
        if (parentId === undefined) {
            parentId = this.currentFolderId;
        }

        try {
            const files = await API.file.list(parentId);
            this.currentFiles = files;
            this.currentFolderId = parentId;
            this.renderFileList(files);
            this.updateFileCount(files.length);
            this.updateBreadcrumb();
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 渲染文件列表
    renderFileList(files) {
        const fileList = document.getElementById('file-list');
        const emptyState = document.getElementById('empty-state');

        if (!files || files.length === 0) {
            fileList.innerHTML = '';
            fileList.classList.add('hidden');
            emptyState.classList.remove('hidden');
            return;
        }

        emptyState.classList.add('hidden');
        fileList.classList.remove('hidden');

        fileList.innerHTML = files.map(file => this.renderFileItem(file)).join('');

        // 绑定文件项事件
        fileList.querySelectorAll('.file-item').forEach(item => {
            const fileId = parseInt(item.dataset.id);
            const fileType = item.dataset.type;

            // 双击文件夹进入
            item.addEventListener('dblclick', () => {
                if (fileType === 'FOLDER') {
                    this.enterFolder(fileId);
                }
            });

            // 单击选中（可扩展）
            item.addEventListener('click', (e) => {
                // 避免点击操作按钮时触发
                if (e.target.closest('.file-action-btn')) {
                    return;
                }
            });
        });

        // 绑定操作按钮事件
        fileList.querySelectorAll('[data-action]').forEach(btn => {
            btn.addEventListener('click', (e) => {
                e.stopPropagation();
                const action = btn.dataset.action;
                const fileId = parseInt(btn.dataset.id);
                const fileName = btn.dataset.name;
                const fileType = btn.dataset.type;

                switch (action) {
                    case 'download':
                        this.downloadFile(fileId);
                        break;
                    case 'delete':
                        this.deleteFile(fileId, fileName);
                        break;
                    case 'rename':
                        this.showRenameModal(fileId, fileName);
                        break;
                    case 'move':
                        this.showMoveModal(fileId);
                        break;
                    case 'share':
                        this.showShareModal(fileId, fileName);
                        break;
                }
            });
        });
    },

    // 渲染单个文件项
    renderFileItem(file) {
        const icon = this.getFileIcon(file.type, file.name);
        const size = file.type === 'FOLDER' ? '-' : formatFileSize(file.fileSize);
        const time = formatDate(file.updateTime || file.createTime);

        return `
            <div class="file-item" data-id="${file.id}" data-type="${file.type}" data-name="${file.name}">
                <div class="file-icon">${icon}</div>
                <div class="file-name" title="${file.name}">${file.name}</div>
                <div class="file-size">${size}</div>
                <div class="file-time">${time}</div>
                <div class="file-actions">
                    ${file.type === 'FILE' ? `<button class="btn btn-text file-action-btn" data-action="download" data-id="${file.id}" title="下载">下载</button>` : ''}
                    <button class="btn btn-text file-action-btn" data-action="share" data-id="${file.id}" data-name="${file.name}" data-type="${file.type}" title="分享">分享</button>
                    <button class="btn btn-text file-action-btn" data-action="rename" data-id="${file.id}" data-name="${file.name}" title="重命名">重命名</button>
                    <button class="btn btn-text file-action-btn" data-action="move" data-id="${file.id}" title="移动">移动</button>
                    <button class="btn btn-text file-action-btn" data-action="delete" data-id="${file.id}" data-name="${file.name}" title="删除" style="color:#f56c6c;">删除</button>
                </div>
            </div>
        `;
    },

    // 获取文件图标
    getFileIcon(type, name) {
        if (type === 'FOLDER') return '📁';

        const ext = (name.split('.').pop() || '').toLowerCase();
        const iconMap = {
            'jpg': '🖼️', 'jpeg': '🖼️', 'png': '🖼️', 'gif': '🖼️', 'bmp': '🖼️', 'webp': '🖼️',
            'mp4': '🎬', 'avi': '🎬', 'mov': '🎬', 'mkv': '🎬',
            'mp3': '🎵', 'wav': '🎵', 'flac': '🎵', 'aac': '🎵',
            'pdf': '📕',
            'doc': '📘', 'docx': '📘',
            'xls': '📗', 'xlsx': '📗',
            'ppt': '📙', 'pptx': '📙',
            'txt': '📄', 'md': '📄',
            'zip': '📦', 'rar': '📦', '7z': '📦', 'tar': '📦', 'gz': '📦',
            'js': '📜', 'html': '📜', 'css': '📜', 'json': '📜', 'py': '📜', 'java': '📜',
            'exe': '⚙️', 'msi': '⚙️',
        };

        return iconMap[ext] || '📄';
    },

    // 进入文件夹
    enterFolder(folderId) {
        this.breadcrumbPath.push({
            id: this.currentFolderId,
            name: this.getCurrentFolderName(),
        });
        this.loadFiles(folderId);
    },

    // 获取当前文件夹名称
    getCurrentFolderName() {
        if (this.currentFolderId === 0) return '我的网盘';
        const current = this.currentFiles.find(f => f.id === this.currentFolderId);
        return current ? current.name : '未知';
    },

    // 更新面包屑
    updateBreadcrumb() {
        const breadcrumb = document.getElementById('breadcrumb');
        let html = `<span class="breadcrumb-item" data-id="0">我的网盘</span>`;

        this.breadcrumbPath.forEach(item => {
            html += `<span class="breadcrumb-separator">/</span>`;
            html += `<span class="breadcrumb-item" data-id="${item.id}">${item.name}</span>`;
        });

        // 当前目录
        if (this.currentFolderId !== 0) {
            const currentName = this.getCurrentFolderNameFromTree();
            if (currentName) {
                html += `<span class="breadcrumb-separator">/</span>`;
                html += `<span>${currentName}</span>`;
            }
        }

        breadcrumb.innerHTML = html;

        // 绑定点击事件
        breadcrumb.querySelectorAll('.breadcrumb-item').forEach(item => {
            item.addEventListener('click', () => {
                const id = parseInt(item.dataset.id);
                this.navigateTo(id);
            });
        });
    },

    // 从目录树获取文件夹名称
    getCurrentFolderNameFromTree() {
        const findFolder = (nodes) => {
            for (const node of nodes) {
                if (node.id === this.currentFolderId) return node.name;
                if (node.children && node.children.length > 0) {
                    const found = findFolder(node.children);
                    if (found) return found;
                }
            }
            return null;
        };
        return findFolder(this.folderTree);
    },

    // 导航到指定目录
    navigateTo(folderId) {
        if (folderId === 0) {
            this.breadcrumbPath = [];
        } else {
            // 找到对应的路径层级
            const index = this.breadcrumbPath.findIndex(p => p.id === folderId);
            if (index >= 0) {
                this.breadcrumbPath = this.breadcrumbPath.slice(0, index);
            }
        }
        this.loadFiles(folderId);
    },

    // 更新文件数量
    updateFileCount(count) {
        document.getElementById('file-count').textContent = `共 ${count} 个文件`;
    },

    // 切换视图模式
    switchViewMode(mode) {
        const fileList = document.getElementById('file-list');
        fileList.classList.remove('list-view', 'grid-view');
        fileList.classList.add(mode + '-view');
    },

    // 新建文件夹
    async createFolder() {
        const name = document.getElementById('new-folder-name').value.trim();
        if (!name) {
            showToast('请输入文件夹名称', 'error');
            return;
        }

        try {
            await API.file.createFolder(this.currentFolderId, name);
            showToast('创建成功', 'success');
            closeModal('new-folder-modal');
            this.loadFiles();
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 处理文件上传
    handleFileUpload(files) {
        if (!files || files.length === 0) return;

        openModal('upload-modal');
        const uploadList = document.getElementById('upload-list');
        uploadList.innerHTML = '';

        Array.from(files).forEach(file => {
            const itemEl = document.createElement('div');
            itemEl.className = 'upload-item';
            itemEl.innerHTML = `
                <div class="upload-item-name">${file.name}</div>
                <div class="upload-progress-bar">
                    <div class="upload-progress" style="width: 0%"></div>
                </div>
                <div class="upload-item-status">准备上传...</div>
            `;
            uploadList.appendChild(itemEl);

            // 上传文件
            this.uploadFileWithChunks(file, itemEl);
        });
    },

    // 分片上传文件
    async uploadFileWithChunks(file, itemEl) {
        const progressBar = itemEl.querySelector('.upload-progress');
        const statusEl = itemEl.querySelector('.upload-item-status');

        try {
            const totalChunks = Math.ceil(file.size / this.CHUNK_SIZE);
            const uploadId = this.generateUploadId();

            statusEl.textContent = `上传中... 0/${totalChunks} 分片`;

            // 上传所有分片
            for (let i = 0; i < totalChunks; i++) {
                const start = i * this.CHUNK_SIZE;
                const end = Math.min(start + this.CHUNK_SIZE, file.size);
                const chunk = file.slice(start, end);

                // 检查是否已上传（秒传）
                const exists = await API.file.checkChunk(uploadId, i);
                if (!exists) {
                    await API.file.uploadChunk(uploadId, i, chunk);
                }

                const percent = Math.round(((i + 1) / totalChunks) * 100);
                progressBar.style.width = percent + '%';
                statusEl.textContent = `上传中... ${i + 1}/${totalChunks} 分片`;
            }

            // 合并分片
            statusEl.textContent = '合并中...';
            await API.file.mergeChunks(
                this.currentFolderId,
                uploadId,
                file.name,
                totalChunks,
                file.size
            );

            progressBar.style.width = '100%';
            statusEl.textContent = '上传完成';
            showToast(`${file.name} 上传成功`, 'success');

            // 刷新文件列表
            this.loadFiles();
        } catch (error) {
            progressBar.classList.add('error');
            statusEl.textContent = '上传失败: ' + error.message;
            showToast(`${file.name} 上传失败: ${error.message}`, 'error');
        }
    },

    // 生成上传任务ID
    generateUploadId() {
        return 'upload_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
    },

    // 下载文件
    downloadFile(fileId) {
        API.file.download(fileId);
    },

    // 删除文件
    async deleteFile(fileId, fileName) {
        if (!confirm(`确定要删除 "${fileName}" 吗？`)) return;

        try {
            await API.file.delete(fileId);
            showToast('删除成功', 'success');
            this.loadFiles();
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 显示重命名弹窗
    showRenameModal(fileId, fileName) {
        this.currentActionFileId = fileId;
        document.getElementById('rename-input').value = fileName;
        openModal('rename-modal');
    },

    // 确认重命名
    async confirmRename() {
        const newName = document.getElementById('rename-input').value.trim();
        if (!newName) {
            showToast('请输入新名称', 'error');
            return;
        }

        try {
            await API.file.rename(this.currentActionFileId, newName);
            showToast('重命名成功', 'success');
            closeModal('rename-modal');
            this.loadFiles();
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 显示移动弹窗
    async showMoveModal(fileId) {
        this.currentActionFileId = fileId;
        this.moveTargetId = 0;

        try {
            const tree = await API.file.tree();
            this.renderMoveFolderTree(tree);
            openModal('move-modal');
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 渲染移动文件夹树
    renderMoveFolderTree(tree) {
        const container = document.getElementById('move-folder-tree');
        let html = `<div class="tree-node active" data-id="0">
            <span class="icon">📁</span>
            <span>我的网盘</span>
        </div>`;

        const renderNode = (nodes, level) => {
            nodes.forEach(node => {
                html += `<div class="tree-node" data-id="${node.id}" style="padding-left: ${12 + level * 20}px;">
                    <span class="icon">📁</span>
                    <span>${node.name}</span>
                </div>`;
                if (node.children && node.children.length > 0) {
                    renderNode(node.children, level + 1);
                }
            });
        };

        renderNode(tree, 1);
        container.innerHTML = html;

        // 绑定点击事件
        container.querySelectorAll('.tree-node').forEach(node => {
            node.addEventListener('click', (e) => {
                e.stopPropagation();
                container.querySelectorAll('.tree-node').forEach(n => n.classList.remove('active'));
                node.classList.add('active');
                this.moveTargetId = parseInt(node.dataset.id);
            });
        });
    },

    // 确认移动
    async confirmMove() {
        try {
            await API.file.move(this.currentActionFileId, this.moveTargetId);
            showToast('移动成功', 'success');
            closeModal('move-modal');
            this.loadFiles();
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 显示分享弹窗
    showShareModal(fileId, fileName) {
        this.currentActionFileId = fileId;
        document.getElementById('share-type').value = 'PUBLIC';
        document.getElementById('share-password').value = '';
        document.getElementById('share-expire').value = '';
        document.getElementById('share-password-group').style.display = 'none';
        document.getElementById('share-result').classList.add('hidden');
        openModal('share-modal');
    },

    // 创建分享
    async createShare() {
        const shareType = document.getElementById('share-type').value;
        const password = document.getElementById('share-password').value.trim();
        const expireDays = document.getElementById('share-expire').value;

        if (shareType === 'PRIVATE' && (!password || password.length < 4)) {
            showToast('私密分享需要设置至少4位密码', 'error');
            return;
        }

        try {
            const result = await API.share.create(
                this.currentActionFileId,
                shareType,
                shareType === 'PRIVATE' ? password : null,
                expireDays ? parseInt(expireDays) : null
            );

            // 显示分享链接
            const shareLink = window.location.origin + window.location.pathname + '#/share/' + result.shareCode;
            document.getElementById('share-link').value = shareLink;
            document.getElementById('share-code-display').textContent =
                `提取码: ${result.shareCode}` + (shareType === 'PRIVATE' ? ` (密码: ${password})` : '');
            document.getElementById('share-result').classList.remove('hidden');

            showToast('分享创建成功', 'success');

            // 刷新分享列表
            ShareManager.loadShareList();
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 加载目录树
    async loadFolderTree() {
        try {
            const tree = await API.file.tree();
            this.folderTree = tree;
            this.renderFolderTree(tree);
        } catch (error) {
            console.error('加载目录树失败:', error);
        }
    },

    // 渲染目录树
    renderFolderTree(tree) {
        const container = document.getElementById('folder-tree');
        let html = `<div class="tree-node ${this.currentFolderId === 0 ? 'active' : ''}" data-id="0">
            <span class="icon">🏠</span>
            <span>我的网盘</span>
        </div>`;

        const renderNode = (nodes, level) => {
            nodes.forEach(node => {
                html += `<div class="tree-node" data-id="${node.id}" style="padding-left: ${12 + level * 16}px;">
                    <span class="icon">📁</span>
                    <span>${node.name}</span>
                </div>`;
                if (node.children && node.children.length > 0) {
                    renderNode(node.children, level + 1);
                }
            });
        };

        renderNode(tree, 1);
        container.innerHTML = html;

        // 绑定点击事件
        container.querySelectorAll('.tree-node').forEach(node => {
            node.addEventListener('click', () => {
                const id = parseInt(node.dataset.id);
                container.querySelectorAll('.tree-node').forEach(n => n.classList.remove('active'));
                node.classList.add('active');

                if (id === 0) {
                    this.breadcrumbPath = [];
                } else {
                    this.breadcrumbPath = [{ id: 0, name: '我的网盘' }];
                }
                this.loadFiles(id);
            });
        });
    },

    // 搜索文件
    async handleSearch() {
        const keyword = document.getElementById('search-input').value.trim();
        if (!keyword) {
            this.loadFiles();
            return;
        }

        try {
            const files = await API.file.search(keyword);
            this.currentFiles = files;
            this.renderFileList(files);
            this.updateFileCount(files.length);

            // 更新面包屑显示搜索状态
            const breadcrumb = document.getElementById('breadcrumb');
            breadcrumb.innerHTML = `<span>搜索: "${keyword}" (${files.length}个结果)</span>`;
        } catch (error) {
            showToast(error.message, 'error');
        }
    },
};
