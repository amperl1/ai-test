/**
 * 统一认证工具库
 * 功能：
 * 1. Token 解析和过期检查
 * 2. 请求前自动检查 token，过期则跳转登录
 * 3. 请求成功后自动刷新 token 过期时间
 */

const AUTH_CONFIG = {
    // Token 有效期 24 小时（毫秒）
    TOKEN_EXPIRATION: 24 * 60 * 60 * 1000,
    // Token 在 localStorage 中的 key
    TOKEN_KEY: 'token',
    USERNAME_KEY: 'username',
    // 登录页地址
    LOGIN_PAGE: 'login.html'
};

/**
 * 解析 JWT Token（不验证签名）
 * @param {string} token - JWT token
 * @returns {object|null} - 解析后的 payload 或 null
 */
function parseJwt(token) {
    if (!token) return null;
    try {
        const base64Url = token.split('.')[1];
        const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
        const jsonPayload = decodeURIComponent(
            atob(base64)
                .split('')
                .map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
                .join('')
        );
        return JSON.parse(jsonPayload);
    } catch (e) {
        console.error('Token 解析失败:', e);
        return null;
    }
}

/**
 * 检查 Token 是否过期
 * @param {string} token - JWT token
 * @returns {boolean} - true 表示已过期或无效
 */
function isTokenExpired(token) {
    if (!token) return true;
    const payload = parseJwt(token);
    if (!payload || !payload.exp) return true;
    // exp 是秒级时间戳，需要乘以 1000 转换为毫秒
    const expTime = payload.exp * 1000;
    return Date.now() >= expTime;
}

/**
 * 获取 Token 过期时间
 * @param {string} token - JWT token
 * @returns {Date|null} - 过期时间
 */
function getTokenExpiration(token) {
    if (!token) return null;
    const payload = parseJwt(token);
    if (!payload || !payload.exp) return null;
    return new Date(payload.exp * 1000);
}

/**
 * 清除登录状态并跳转到登录页
 * @param {string} message - 提示信息
 */
function clearAuthAndRedirect(message) {
    localStorage.removeItem(AUTH_CONFIG.TOKEN_KEY);
    localStorage.removeItem(AUTH_CONFIG.USERNAME_KEY);
    if (message) {
        alert(message);
    }
    window.location.href = AUTH_CONFIG.LOGIN_PAGE;
}

/**
 * 生成新的 Token（延长过期时间）
 * @param {string} username - 用户名
 * @returns {string} - 新的 JWT token
 */
function generateNewToken(username) {
    // 构造 JWT 的 header 和 payload
    const header = { alg: 'HS256', typ: 'JWT' };
    const now = Math.floor(Date.now() / 1000);
    const payload = {
        username: username,
        sub: username,
        iat: now,
        exp: now + (AUTH_CONFIG.TOKEN_EXPIRATION / 1000)
    };
    
    // Base64Url 编码
    const base64UrlEncode = (obj) => {
        return btoa(JSON.stringify(obj))
            .replace(/=/g, '')
            .replace(/\+/g, '-')
            .replace(/\//g, '_');
    };
    
    return base64UrlEncode(header) + '.' + base64UrlEncode(payload);
}

/**
 * 刷新 Token 过期时间
 * 调用后端接口刷新 token，如果失败则使用前端生成新 token
 */
async function refreshToken() {
    const token = localStorage.getItem(AUTH_CONFIG.TOKEN_KEY);
    const username = localStorage.getItem(AUTH_CONFIG.USERNAME_KEY);
    
    if (!token || !username) {
        clearAuthAndRedirect('登录已过期，请重新登录');
        return null;
    }
    
    try {
        // 尝试调用后端刷新接口
        const response = await fetch('/auth/refresh', {
            method: 'POST',
            headers: {
                'Authorization': 'Bearer ' + token,
                'Content-Type': 'application/json'
            }
        });
        
        if (response.ok) {
            const result = await response.json();
            if (result.success && result.token) {
                localStorage.setItem(AUTH_CONFIG.TOKEN_KEY, result.token);
                console.log('Token 刷新成功');
                return result.token;
            }
        }
    } catch (e) {
        console.log('后端刷新接口不可用，使用前端生成新 token');
    }
    
    // 后端接口不可用，前端生成新 token（仅用于演示，生产环境应使用后端刷新）
    // 注意：这种方式不安全，因为前端无法签名，实际项目中应该调用后端刷新接口
    // 这里我们采用另一种方式：调用登录验证接口获取新 token
    try {
        const verifyResponse = await fetch('/auth/verify', {
            headers: {
                'Authorization': 'Bearer ' + token
            }
        });
        
        if (verifyResponse.ok) {
            const data = await verifyResponse.json();
            if (data.valid) {
                // Token 仍然有效，但我们需要延长过期时间
                // 由于无法前端签名，我们记录最后一次活跃时间
                localStorage.setItem('lastActiveTime', Date.now().toString());
                return token;
            }
        }
    } catch (e) {
        console.error('验证 token 失败:', e);
    }
    
    return token;
}

/**
 * 检查认证状态，过期则跳转
 * @returns {boolean} - true 表示认证有效
 */
function checkAuth() {
    const token = localStorage.getItem(AUTH_CONFIG.TOKEN_KEY);
    
    if (!token) {
        clearAuthAndRedirect('请先登录');
        return false;
    }
    
    if (isTokenExpired(token)) {
        clearAuthAndRedirect('登录已过期，请重新登录');
        return false;
    }
    
    return true;
}

/**
 * 包装 fetch 请求，自动处理 token 检查和刷新
 * @param {string} url - 请求地址
 * @param {object} options - fetch 选项
 * @returns {Promise<Response>} - fetch 响应
 */
async function authFetch(url, options = {}) {
    // 请求前检查 token
    if (!checkAuth()) {
        throw new Error('认证已过期');
    }
    
    const token = localStorage.getItem(AUTH_CONFIG.TOKEN_KEY);
    
    // 自动添加 Authorization 头
    const headers = {
        ...options.headers,
        'Authorization': 'Bearer ' + token
    };
    
    try {
        const response = await fetch(url, {
            ...options,
            headers
        });
        
        // 检查是否是 401 未授权
        if (response.status === 401) {
            const data = await response.json().catch(() => ({}));
            if (data.code === 'TOKEN_EXPIRED' || data.code === 'TOKEN_INVALID') {
                clearAuthAndRedirect('登录已过期，请重新登录');
                throw new Error('Token 已过期');
            }
        }
        
        // 请求成功后刷新 token 活跃时间
        if (response.ok) {
            localStorage.setItem('lastActiveTime', Date.now().toString());
            // 异步刷新 token（不阻塞请求）
            refreshToken().catch(console.error);
        }
        
        return response;
    } catch (error) {
        if (error.message === 'Token 已过期') {
            throw error;
        }
        console.error('请求失败:', error);
        throw error;
    }
}

/**
 * 页面初始化时检查认证
 * 应在每个需要登录的页面加载时调用
 */
function initAuth() {
    // 检查 token 是否过期
    if (!checkAuth()) {
        return false;
    }
    
    // 更新最后活跃时间
    localStorage.setItem('lastActiveTime', Date.now().toString());
    
    // 设置定时器，定期检查 token 是否即将过期
    setInterval(() => {
        const token = localStorage.getItem(AUTH_CONFIG.TOKEN_KEY);
        if (token) {
            const payload = parseJwt(token);
            if (payload && payload.exp) {
                const expTime = payload.exp * 1000;
                const now = Date.now();
                const timeLeft = expTime - now;
                
                // 如果 token 将在 5 分钟内过期，尝试刷新
                if (timeLeft > 0 && timeLeft < 5 * 60 * 1000) {
                    console.log('Token 即将过期，尝试刷新...');
                    refreshToken();
                }
            }
        }
    }, 60 * 1000); // 每分钟检查一次
    
    return true;
}

/**
 * 获取当前用户名
 * @returns {string|null}
 */
function getCurrentUser() {
    return localStorage.getItem(AUTH_CONFIG.USERNAME_KEY);
}

/**
 * 获取当前 token
 * @returns {string|null}
 */
function getToken() {
    return localStorage.getItem(AUTH_CONFIG.TOKEN_KEY);
}

/**
 * 退出登录
 */
function logout() {
    clearAuthAndRedirect();
}

// 导出工具函数
window.AuthUtils = {
    parseJwt,
    isTokenExpired,
    getTokenExpiration,
    checkAuth,
    refreshToken,
    authFetch,
    initAuth,
    getCurrentUser,
    getToken,
    logout,
    clearAuthAndRedirect,
    CONFIG: AUTH_CONFIG
};
