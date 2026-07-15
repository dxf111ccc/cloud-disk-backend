/**
 * 分享管理模块
 */

const ShareManager = {
    currentShareCode: null,

    // 初始化
    init() {
        // 检查是否是分享页面
        const hash = window.location.hash;
        if (hash.startsWith('#/share/')) {
            const code = hash.replace('#/share/', '');
            this.showSharePage(code);
        }
    },

    // 显示分享页面
    async showSharePage(code) {
        this.currentShareCode = code;

        document.getElementById('auth-page').classList.add('hidden');
        document.getElementById('main-page').classList.add('hidden');
        document.getElementById('share-page').classList.remove('hidden');

        try {
            const detail = await API.share.getDetail(code);
            this.renderShareDetail(detail);
        } catch (error) {
            document.getElementById('share-detail').innerHTML = `
                <div style="text-align: center; padding: 40px;">
                    <div style="font-size: 48px; margin-bottom: 16px;">😔</div>
                    <h3>分享链接不存在或已失效</h3>
                    <p style="color: #909399; margin-top: 8px;">${error.message}</p>
                </div>
            `;
            document.getElementById('share-password-form').classList.add('hidden');
            document.getElementById('share-file-info').classList.add('hidden');
        }
    },

    // 渲染分享详情
    renderShareDetail(detail) {
        const file = detail.file;
        const sharer = detail.sharer;
        const icon = FileManager.getFileIcon(file.type, file.name);
        const size = file.type === 'FOLDER' ? '-' : formatFileSize(file.fileSize);

        let html = `
            <div class="share-detail-header">
                <div class="share-detail-icon">${icon}</div>
                <div class="share-detail-info">
                    <h2>${file.name}</h2>
                    <div class="share-detail-meta">
                        大小: ${size} | 浏览: ${detail.viewCount}次
                    </div>
                </div>
            </div>
            <div class="share-sharer">
                <span>👤</span>
                <span>${sharer.nickname || '匿名用户'} 分享</span>
            </div>
        `;

        document.getElementById('share-detail').innerHTML = html;

        // 如果是私密分享，显示密码输入框
        if (detail.hasPassword) {
            document.getElementById('share-password-form').classList.remove('hidden');
            document.getElementById('share-file-info').classList.add('hidden');

            // 绑定密码提交事件
            document.getElementById('share-password-submit').onclick = () => {
                this.submitPassword();
            };

            document.getElementById('share-password-input').onkeypress = (e) => {
                if (e.key === 'Enter') {
                    this.submitPassword();
                }
            };
        } else {
            // 公开分享，直接访问
            this.accessShare(null);
        }
    },

    // 提交密码
    async submitPassword() {
        const password = document.getElementById('share-password-input').value.trim();
        if (!password) {
            showToast('请输入提取码', 'error');
            return;
        }

        await this.accessShare(password);
    },

    // 访问分享
    async accessShare(password) {
        try {
            const result = await API.share.access(this.currentShareCode, password);

            document.getElementById('share-password-form').classList.add('hidden');
            document.getElementById('share-file-info').classList.remove('hidden');

            const icon = FileManager.getFileIcon(result.fileType, result.fileName);
            const size = result.fileType === 'FOLDER' ? '-' : formatFileSize(result.fileSize);

            document.getElementById('share-file-info').innerHTML = `
                <div class="share-actions">
                    <button class="btn btn-primary" onclick="ShareManager.downloadSharedFile()">
                        ${result.fileType === 'FOLDER' ? '查看文件夹' : '下载文件'}
                    </button>
                    <button class="btn btn-default" onclick="ShareManager.saveToDisk()">
                        保存到我的网盘
                    </button>
                </div>
            `;

            // 保存分享信息供后续使用
            this.sharedFileInfo = result;
        } catch (error) {
            if (error.message.includes('密码')) {
                showToast(error.message, 'error');
            } else {
                showToast(error.message, 'error');
            }
        }
    },

    // 下载分享文件
    downloadSharedFile() {
        if (!this.sharedFileInfo) return;

        // 构建下载链接（需要传递分享码和访问凭证）
        const token = API.getToken();
        const url = `/api/file/${this.sharedFileInfo.fileId}/download?shareCode=${this.currentShareCode}`;

        // 如果是分享下载，需要特殊处理（实际项目中应该有专门的分享下载接口）
        // 这里简单提示需要登录
        if (!token) {
            showToast('请先登录后下载', 'info');
            setTimeout(() => {
                window.location.hash = '#/login';
            }, 1500);
            return;
        }

        API.file.download(this.sharedFileInfo.fileId);
    },

    // 保存到网盘（简化实现，实际需要转存功能）
    saveToDisk() {
        const token = API.getToken();
        if (!token) {
            showToast('请先登录后保存', 'info');
            setTimeout(() => {
                window.location.hash = '#/login';
            }, 1500);
            return;
        }
        showToast('保存功能开发中...', 'info');
    },

    // 加载我的分享列表
    async loadShareList() {
        try {
            const shares = await API.share.list();
            this.renderShareSidebar(shares);
        } catch (error) {
            console.error('加载分享列表失败:', error);
        }
    },

    // 渲染侧边栏分享列表
    renderShareSidebar(shares) {
        const container = document.getElementById('share-list-sidebar');

        if (!shares || shares.length === 0) {
            container.innerHTML = '<div style="padding: 8px 12px; color: #909399; font-size: 12px;">暂无分享</div>';
            return;
        }

        container.innerHTML = shares.slice(0, 10).map(share => `
            <div class="share-item-sidebar" data-code="${share.shareCode}" title="${share.shareCode}">
                ${share.shareCode}
                <span style="color: #909399; font-size: 11px;">
                    (${share.viewCount}次浏览)
                </span>
            </div>
        `).join('');

        // 绑定点击事件
        container.querySelectorAll('.share-item-sidebar').forEach(item => {
            item.addEventListener('click', () => {
                const code = item.dataset.code;
                window.open('#/share/' + code, '_blank');
            });
        });
    },
};
