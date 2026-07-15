/**
 * 登录注册模块
 */

const Auth = {
    // 初始化
    init() {
        this.bindEvents();
        this.checkLoginStatus();
    },

    // 绑定事件
    bindEvents() {
        // Tab 切换
        document.querySelectorAll('.auth-tab').forEach(tab => {
            tab.addEventListener('click', () => {
                const targetTab = tab.dataset.tab;
                this.switchTab(targetTab);
            });
        });

        // 登录表单提交
        document.getElementById('login-form').addEventListener('submit', (e) => {
            e.preventDefault();
            this.handleLogin();
        });

        // 注册表单提交
        document.getElementById('register-form').addEventListener('submit', (e) => {
            e.preventDefault();
            this.handleRegister();
        });

        // 退出登录
        document.getElementById('logout-btn').addEventListener('click', () => {
            this.logout();
        });
    },

    // 切换 tab
    switchTab(tab) {
        document.querySelectorAll('.auth-tab').forEach(t => {
            t.classList.toggle('active', t.dataset.tab === tab);
        });

        document.querySelectorAll('.auth-form').forEach(f => {
            f.classList.remove('active');
        });

        document.getElementById(tab + '-form').classList.add('active');
    },

    // 处理登录
    async handleLogin() {
        const username = document.getElementById('login-username').value.trim();
        const password = document.getElementById('login-password').value;

        if (!username || !password) {
            showToast('请输入用户名和密码', 'error');
            return;
        }

        try {
            const result = await API.user.login(username, password);
            API.setToken(result.token);

            // 保存用户信息
            localStorage.setItem('userInfo', JSON.stringify(result.user));

            showToast('登录成功', 'success');

            // 跳转到主页
            setTimeout(() => {
                window.location.hash = '#/';
            }, 500);
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 处理注册
    async handleRegister() {
        const username = document.getElementById('register-username').value.trim();
        const nickname = document.getElementById('register-nickname').value.trim();
        const password = document.getElementById('register-password').value;

        if (!username || !password) {
            showToast('请填写完整信息', 'error');
            return;
        }

        if (username.length < 3 || username.length > 20) {
            showToast('用户名长度应为3-20个字符', 'error');
            return;
        }

        if (password.length < 6) {
            showToast('密码长度不能少于6位', 'error');
            return;
        }

        try {
            await API.user.register(username, password, nickname);
            showToast('注册成功，请登录', 'success');

            // 切换到登录
            setTimeout(() => {
                this.switchTab('login');
                document.getElementById('login-username').value = username;
                document.getElementById('login-password').focus();
            }, 1000);
        } catch (error) {
            showToast(error.message, 'error');
        }
    },

    // 退出登录
    logout() {
        API.removeToken();
        localStorage.removeItem('userInfo');
        window.location.hash = '#/login';
        showToast('已退出登录', 'info');
    },

    // 检查登录状态
    checkLoginStatus() {
        const token = API.getToken();
        const hash = window.location.hash;

        // 分享页面不需要登录
        if (hash.startsWith('#/share/')) {
            return;
        }

        if (!token) {
            if (hash !== '#/login' && hash !== '#/register') {
                window.location.hash = '#/login';
            }
        } else {
            // 已登录，获取用户信息
            this.fetchUserInfo();
        }
    },

    // 获取用户信息
    async fetchUserInfo() {
        try {
            const userInfo = await API.user.getInfo();
            localStorage.setItem('userInfo', JSON.stringify(userInfo));
            document.getElementById('user-nickname').textContent = userInfo.nickname || userInfo.username;
        } catch (error) {
            // Token 失效
            API.removeToken();
            localStorage.removeItem('userInfo');
            window.location.hash = '#/login';
        }
    },

    // 显示登录页面
    showLoginPage() {
        document.getElementById('auth-page').classList.remove('hidden');
        document.getElementById('main-page').classList.add('hidden');
        document.getElementById('share-page').classList.add('hidden');
    },

    // 显示主页面
    showMainPage() {
        document.getElementById('auth-page').classList.add('hidden');
        document.getElementById('main-page').classList.remove('hidden');
        document.getElementById('share-page').classList.add('hidden');

        // 更新用户昵称
        const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}');
        if (userInfo.nickname || userInfo.username) {
            document.getElementById('user-nickname').textContent = userInfo.nickname || userInfo.username;
        }
    },
};
