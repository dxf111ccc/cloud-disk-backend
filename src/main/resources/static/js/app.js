/**
 * 主应用 - 路由和工具函数
 */

// ========== 工具函数 ==========

/**
 * 显示 Toast 提示
 */
function showToast(message, type = 'info') {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.className = 'toast ' + type;
    toast.classList.remove('hidden');

    setTimeout(() => {
        toast.classList.add('hidden');
    }, 2500);
}

/**
 * 打开弹窗
 */
function openModal(id) {
    document.getElementById(id).classList.remove('hidden');
}

/**
 * 关闭弹窗
 */
function closeModal(id) {
    document.getElementById(id).classList.add('hidden');
}

/**
 * 复制分享链接
 */
function copyShareLink() {
    const input = document.getElementById('share-link');
    input.select();
    document.execCommand('copy');
    showToast('链接已复制到剪贴板', 'success');
}

/**
 * 格式化文件大小
 */
function formatFileSize(bytes) {
    if (bytes === 0 || !bytes) return '0 B';

    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    const digitGroups = Math.floor(Math.log10(bytes) / Math.log10(1024));
    const unitIndex = Math.min(digitGroups, units.length - 1);

    return (bytes / Math.pow(1024, unitIndex)).toFixed(2) + ' ' + units[unitIndex];
}

/**
 * 格式化日期
 */
function formatDate(dateStr) {
    if (!dateStr) return '';

    const date = new Date(dateStr);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');

    return `${year}-${month}-${day} ${hours}:${minutes}`;
}

// ========== 路由系统 ==========

const Router = {
    routes: {},

    // 初始化路由
    init() {
        window.addEventListener('hashchange', () => this.handleRoute());
        this.handleRoute();
    },

    // 处理路由
    handleRoute() {
        const hash = window.location.hash || '#/';

        // 分享页面
        if (hash.startsWith('#/share/')) {
            const code = hash.replace('#/share/', '');
            ShareManager.showSharePage(code);
            return;
        }

        // 登录/注册页面
        if (hash === '#/login' || hash === '#/register') {
            Auth.showLoginPage();
            if (hash === '#/register') {
                Auth.switchTab('register');
            } else {
                Auth.switchTab('login');
            }
            return;
        }

        // 主页面（需要登录）
        const token = API.getToken();
        if (!token) {
            window.location.hash = '#/login';
            return;
        }

        // 显示主页面
        Auth.showMainPage();

        // 加载数据
        this.loadMainData();
    },

    // 加载主页数据
    async loadMainData() {
        // 加载用户信息
        await Auth.fetchUserInfo();

        // 加载目录树
        FileManager.loadFolderTree();

        // 加载文件列表
        FileManager.loadFiles(0);

        // 加载分享列表
        ShareManager.loadShareList();
    },
};

// ========== 应用初始化 ==========

document.addEventListener('DOMContentLoaded', () => {
    // 初始化各模块
    Auth.init();
    FileManager.init();
    ShareManager.init();

    // 初始化路由
    Router.init();

    // 点击弹窗外部关闭
    document.querySelectorAll('.modal').forEach(modal => {
        modal.addEventListener('click', (e) => {
            if (e.target === modal) {
                modal.classList.add('hidden');
            }
        });
    });
});
