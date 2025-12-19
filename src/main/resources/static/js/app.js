// 忽略浏览器插件导致的错误
window.addEventListener('unhandledrejection', event => {
    if (event.reason && event.reason.message && 
        event.reason.message.includes('message channel closed')) {
        event.preventDefault();
    }
});

// API 基础路径
const API_BASE_URL = '/api';

// 存储 token
let token = localStorage.getItem('token');
let currentUser = null;
let currentPage = 1;
let pageSize = 10;

// 初始化
document.addEventListener('DOMContentLoaded', function() {
    checkLoginStatus();
    setupEventListeners();
});

// 检查登录状态
async function checkLoginStatus() {
    if (token) {
        try {
            const response = await fetch(`${API_BASE_URL}/user/get/login`, {
                headers: {
                    'Authorization': `Bearer ${token}`
                }
            });
            if (response.ok) {
                const result = await response.json();
                if (result.code === 0) {
                    currentUser = result.data;
                    updateAuthUI(true);
                    showPage('home');
                    return;
                }
            }
        } catch (error) {
            console.error('检查登录状态失败:', error);
        }
    }
    updateAuthUI(false);
    showPage('login');
}

// 更新认证UI
function updateAuthUI(isLoggedIn) {
    const authLink = document.getElementById('authLink');
    if (isLoggedIn && currentUser) {
        authLink.textContent = currentUser.userName || currentUser.userAccount;
        authLink.onclick = () => showPage('profile');
    } else {
        authLink.textContent = '登录';
        authLink.onclick = () => showPage('login');
    }
}

// 设置事件监听器
function setupEventListeners() {
    // 登录表单
    document.getElementById('loginForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const userAccount = document.getElementById('loginAccount').value;
        const userPassword = document.getElementById('loginPassword').value;
        
        try {
            const response = await fetch(`${API_BASE_URL}/user/login`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ userAccount, userPassword })
            });
            
            const result = await response.json();
            if (result.code === 0) {
                token = result.data.token;
                localStorage.setItem('token', token);
                currentUser = result.data;
                showMessage('登录成功！', 'success');
                updateAuthUI(true);
                showPage('home');
            } else {
                showMessage(result.message || '登录失败', 'error');
            }
        } catch (error) {
            showMessage('登录请求失败: ' + error.message, 'error');
        }
    });

    // 注册表单
    document.getElementById('registerForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const userAccount = document.getElementById('regAccount').value;
        const userPassword = document.getElementById('regPassword').value;
        const checkPassword = document.getElementById('regCheckPassword').value;
        
        if (userPassword !== checkPassword) {
            showMessage('两次密码输入不一致', 'error');
            return;
        }
        
        try {
            const response = await fetch(`${API_BASE_URL}/user/register`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ userAccount, userPassword, checkPassword })
            });
            
            const result = await response.json();
            if (result.code === 0) {
                showMessage('注册成功！请登录', 'success');
                showPage('login');
            } else {
                showMessage(result.message || '注册失败', 'error');
            }
        } catch (error) {
            showMessage('注册请求失败: ' + error.message, 'error');
        }
    });

    // 图表生成表单
    document.getElementById('chartGenForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        
        if (!token) {
            showMessage('请先登录', 'error');
            showPage('login');
            return;
        }
        
        const name = document.getElementById('chartName').value;
        const goal = document.getElementById('chartGoal').value;
        const chartType = document.getElementById('chartType').value;
        const file = document.getElementById('chartFile').files[0];
        const isAsync = document.getElementById('asyncMode').checked;
        
        if (!file) {
            showMessage('请选择文件', 'error');
            return;
        }
        
        const formData = new FormData();
        formData.append('file', file);
        formData.append('name', name);
        formData.append('goal', goal);
        if (chartType) {
            formData.append('chartType', chartType);
        }
        
        const endpoint = isAsync ? '/chart/gen/asyncMessage' : '/chart/gen';
        
        try {
            showMessage('正在生成图表，请稍候...', 'info');
            const response = await fetch(`${API_BASE_URL}${endpoint}`, {
                method: 'POST',
                headers: {
                    'Authorization': `Bearer ${token}`
                },
                body: formData
            });
            
            const result = await response.json();
            if (result.code === 0) {
                if (isAsync) {
                    showMessage('图表生成任务已提交，请稍后在"我的图表"中查看', 'success');
                    document.getElementById('chartGenForm').reset();
                } else {
                    showChartResult(result.data);
                    showMessage('图表生成成功！', 'success');
                }
            } else {
                showMessage(result.message || '生成失败', 'error');
            }
        } catch (error) {
            showMessage('生成请求失败: ' + error.message, 'error');
        }
    });
    
    // 个人资料更新表单
    document.getElementById('updateProfileForm').addEventListener('submit', updateProfile);
    
    // 修改密码表单
    document.getElementById('changePasswordForm').addEventListener('submit', changePassword);
}

// 显示图表结果
function showChartResult(data) {
    const contentDiv = document.getElementById('resultContent');
    
    let html = '';
    
    if (data.genChart) {
        // 创建 ECharts 容器
        html += `
            <div class="result-box">
                <h4>📊 图表展示</h4>
                <div id="chartContainer" style="width: 100%; height: 500px; background: white; border-radius: 8px;"></div>
            </div>
        `;
    }
    
    if (data.genResult) {
        html += `
            <div class="result-box">
                <h4>💡 分析结论</h4>
                <div style="line-height: 1.8; color: #333; font-size: 14px;">${data.genResult}</div>
            </div>
        `;
    }
    
    contentDiv.innerHTML = html;
    
    // 渲染 ECharts 图表
    if (data.genChart) {
        try {
            // 等待 DOM 渲染完成
            setTimeout(() => {
                const chartContainer = document.getElementById('chartContainer');
                if (chartContainer) {
                    const myChart = echarts.init(chartContainer);
                    const option = JSON.parse(data.genChart);
                    myChart.setOption(option);
                    
                    // 响应式
                    window.addEventListener('resize', function() {
                        myChart.resize();
                    });
                }
            }, 100);
        } catch (error) {
            console.error('图表渲染失败:', error);
            showMessage('图表渲染失败', 'error');
        }
    }
}

// 加载我的图表
async function loadMyCharts(page = 1) {
    if (!token) {
        showMessage('请先登录', 'error');
        showPage('login');
        return;
    }
    
    const searchName = document.getElementById('searchChartName').value;
    
    try {
        const response = await fetch(`${API_BASE_URL}/chart/my/list/page`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                current: page,
                pageSize: pageSize,
                name: searchName || undefined
            })
        });
        
        const result = await response.json();
        if (result.code === 0) {
            displayCharts(result.data);
        } else {
            showMessage(result.message || '加载失败', 'error');
        }
    } catch (error) {
        showMessage('加载图表失败: ' + error.message, 'error');
    }
}

// 显示图表列表
function displayCharts(pageData) {
    const chartsList = document.getElementById('chartsList');
    const pagination = document.getElementById('pagination');
    
    if (!pageData.records || pageData.records.length === 0) {
        chartsList.innerHTML = '<p style="text-align:center;color:#999;">暂无图表数据</p>';
        pagination.innerHTML = '';
        return;
    }
    
    let html = '';
    pageData.records.forEach(chart => {
        const statusText = chart.status === 'succeed' ? '✅ 成功' : 
                          chart.status === 'running' ? '🔄 生成中' : 
                          chart.status === 'failed' ? '❌ 失败' : '⏳ 等待中';
        
        html += `
            <div class="chart-item">
                <h3>${chart.name || '未命名图表'}</h3>
                <p><strong>状态:</strong> ${statusText}</p>
                <p><strong>目标:</strong> ${chart.goal || '无'}</p>
                <p><strong>图表类型:</strong> ${chart.chartType || '自动'}</p>
                <p><strong>创建时间:</strong> ${formatDate(chart.createTime)}</p>
                <div class="chart-actions">
                    ${chart.status === 'succeed' ? 
                        `<button class="btn btn-secondary" onclick="viewChart(${chart.id})">查看详情</button>` : ''}
                    <button class="btn btn-danger" onclick="deleteChart(${chart.id})">删除</button>
                </div>
            </div>
        `;
    });
    
    chartsList.innerHTML = html;
    
    // 分页
    const totalPages = Math.ceil(pageData.total / pageSize);
    let paginationHtml = '';
    
    if (pageData.current > 1) {
        paginationHtml += `<button onclick="loadMyCharts(${pageData.current - 1})">上一页</button>`;
    }
    
    paginationHtml += `<span>第 ${pageData.current} / ${totalPages} 页</span>`;
    
    if (pageData.current < totalPages) {
        paginationHtml += `<button onclick="loadMyCharts(${pageData.current + 1})">下一页</button>`;
    }
    
    pagination.innerHTML = paginationHtml;
}

// 查看图表详情
async function viewChart(chartId) {
    try {
        const response = await fetch(`${API_BASE_URL}/chart/get?id=${chartId}`, {
            headers: {
                'Authorization': `Bearer ${token}`
            }
        });
        
        const result = await response.json();
        if (result.code === 0) {
            showChartDetail(result.data);
        } else {
            showMessage(result.message || '加载失败', 'error');
        }
    } catch (error) {
        showMessage('加载详情失败: ' + error.message, 'error');
    }
}

// 显示图表详情
function showChartDetail(chart) {
    const modal = document.createElement('div');
    modal.style.cssText = `
        position: fixed;
        top: 0;
        left: 0;
        width: 100%;
        height: 100%;
        background: rgba(0,0,0,0.5);
        display: flex;
        align-items: center;
        justify-content: center;
        z-index: 3000;
    `;
    
    const content = document.createElement('div');
    content.style.cssText = `
        background: white;
        border-radius: 15px;
        padding: 30px;
        max-width: 900px;
        max-height: 80vh;
        overflow-y: auto;
        width: 90%;
    `;
    
    content.innerHTML = `
        <h2 style="color: #667eea; margin-bottom: 20px;">${chart.name}</h2>
        <div class="result-box">
            <h4>🎯 分析目标</h4>
            <p>${chart.goal}</p>
        </div>
        ${chart.genChart ? `
            <div class="result-box">
                <h4>📊 图表展示</h4>
                <div id="modalChartContainer" style="width: 100%; height: 450px; background: white; border-radius: 8px;"></div>
            </div>
        ` : ''}
        ${chart.genResult ? `
            <div class="result-box">
                <h4>💡 分析结论</h4>
                <p>${chart.genResult}</p>
            </div>
        ` : ''}
        <button class="btn btn-primary" onclick="this.closest('[style*=fixed]').remove()">关闭</button>
    `;
    
    modal.appendChild(content);
    document.body.appendChild(modal);
    
    modal.onclick = (e) => {
        if (e.target === modal) modal.remove();
    };
    
    // 渲染 ECharts 图表
    if (chart.genChart) {
        try {
            // 等待 DOM 渲染完成
            setTimeout(() => {
                const chartContainer = document.getElementById('modalChartContainer');
                if (chartContainer) {
                    const myChart = echarts.init(chartContainer);
                    const option = JSON.parse(chart.genChart);
                    myChart.setOption(option);
                }
            }, 100);
        } catch (error) {
            console.error('图表渲染失败:', error);
        }
    }
}

// 删除图表
async function deleteChart(chartId) {
    if (!confirm('确定要删除这个图表吗？')) {
        return;
    }
    
    try {
        const response = await fetch(`${API_BASE_URL}/chart/delete`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({ id: chartId })
        });
        
        const result = await response.json();
        if (result.code === 0) {
            showMessage('删除成功', 'success');
            loadMyCharts(currentPage);
        } else {
            showMessage(result.message || '删除失败', 'error');
        }
    } catch (error) {
        showMessage('删除请求失败: ' + error.message, 'error');
    }
}

// 加载用户信息
async function loadUserProfile() {
    if (!token || !currentUser) {
        showMessage('请先登录', 'error');
        showPage('login');
        return;
    }
    
    // 更新头像
    const avatarImg = document.getElementById('userAvatarImg');
    if (currentUser.userAvatar) {
        avatarImg.src = currentUser.userAvatar;
    }
    
    // 显示基本信息
    const userBasicInfo = document.getElementById('userBasicInfo');
    userBasicInfo.innerHTML = `
        <div class="info-row">
            <span class="info-label">🆔 用户ID</span>
            <span class="info-value">${currentUser.id}</span>
        </div>
        <div class="info-row">
            <span class="info-label">👤 账号</span>
            <span class="info-value">${currentUser.userAccount || '未设置'}</span>
        </div>
        <div class="info-row">
            <span class="info-label">🏷️ 昵称</span>
            <span class="info-value">${currentUser.userName || '未设置'}</span>
        </div>
        <div class="info-row">
            <span class="info-label">📝 简介</span>
            <span class="info-value">${currentUser.userProfile || '还没有简介~'}</span>
        </div>
        <div class="info-row">
            <span class="info-label">👑 角色</span>
            <span class="info-value">${currentUser.userRole === 'admin' ? '管理员' : '普通用户'}</span>
        </div>
        <div class="info-row">
            <span class="info-label">📅 创建时间</span>
            <span class="info-value">${formatDate(currentUser.createTime)}</span>
        </div>
    `;
    
    // 填充编辑表单
    document.getElementById('editUserName').value = currentUser.userName || '';
    document.getElementById('editUserAvatar').value = currentUser.userAvatar || '';
    document.getElementById('editUserProfile').value = currentUser.userProfile || '';
}

// 退出登录
async function logout() {
    try {
        await fetch(`${API_BASE_URL}/user/logout`, {
            method: 'POST',
            headers: {
                'Authorization': `Bearer ${token}`
            }
        });
    } catch (error) {
        console.error('退出登录请求失败:', error);
    }
    
    localStorage.removeItem('token');
    token = null;
    currentUser = null;
    updateAuthUI(false);
    showMessage('已退出登录', 'success');
    showPage('login');
}

// 更换头像提示
function showUploadAvatar() {
    const url = prompt('请输入头像URL地址：', currentUser.userAvatar || '');
    if (url) {
        document.getElementById('editUserAvatar').value = url;
        document.getElementById('userAvatarImg').src = url;
    }
}

// 更新个人资料
async function updateProfile(event) {
    event.preventDefault();
    
    const userName = document.getElementById('editUserName').value.trim();
    const userAvatar = document.getElementById('editUserAvatar').value.trim();
    const userProfile = document.getElementById('editUserProfile').value.trim();
    
    try {
        const response = await fetch(`${API_BASE_URL}/user/update/my`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                id: currentUser.id,
                userName,
                userAvatar,
                userProfile
            })
        });
        
        const result = await response.json();
        if (result.code === 0) {
            showMessage('资料更新成功！', 'success');
            // 重新获取用户信息
            await checkLoginStatus();
            loadUserProfile();
        } else {
            showMessage(result.message || '更新失败', 'error');
        }
    } catch (error) {
        console.error('更新资料失败:', error);
        showMessage('更新失败，请重试', 'error');
    }
}

// 修改密码
async function changePassword(event) {
    event.preventDefault();
    
    const oldPassword = document.getElementById('oldPassword').value;
    const newPassword = document.getElementById('newPassword').value;
    const confirmPassword = document.getElementById('confirmPassword').value;
    
    // 验证
    if (newPassword.length < 8) {
        showMessage('新密码长度不能少于8位', 'error');
        return;
    }
    
    if (newPassword !== confirmPassword) {
        showMessage('两次输入的新密码不一致', 'error');
        return;
    }
    
    if (oldPassword === newPassword) {
        showMessage('新密码不能与旧密码相同', 'error');
        return;
    }
    
    try {
        // 这里需要后端提供修改密码的接口
        showMessage('修改密码功能开发中...', 'info');
        // 清空表单
        document.getElementById('changePasswordForm').reset();
        // TODO: 调用后端修改密码接口
        /*
        const response = await fetch(`${API_BASE_URL}/user/update/password`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                oldPassword,
                newPassword
            })
        });
        
        const result = await response.json();
        if (result.code === 0) {
            showMessage('密码修改成功，请重新登录', 'success');
            logout();
        } else {
            showMessage(result.message || '修改失败', 'error');
        }
        */
    } catch (error) {
        console.error('修改密码失败:', error);
        showMessage('修改失败，请重试', 'error');
    }
}

// 显示页面
function showPage(pageId) {
    // 隐藏所有页面
    document.querySelectorAll('.page').forEach(page => {
        page.style.display = 'none';
    });
    
    // 更新导航链接状态
    document.querySelectorAll('.nav-link').forEach(link => {
        link.classList.remove('active');
    });
    
    // 显示目标页面
    const targetPage = document.getElementById(pageId + 'Page');
    if (targetPage) {
        targetPage.style.display = 'block';
        
        // 根据页面执行特定操作
        if (pageId === 'myCharts') {
            loadMyCharts(1);
        } else if (pageId === 'profile') {
            loadUserProfile();
        }
    }
}

// 显示消息
function showMessage(text, type = 'info') {
    const message = document.createElement('div');
    message.className = `message ${type}`;
    message.textContent = text;
    document.body.appendChild(message);
    
    setTimeout(() => {
        message.style.animation = 'slideIn 0.3s reverse';
        setTimeout(() => message.remove(), 300);
    }, 3000);
}

// 格式化日期
function formatDate(dateString) {
    if (!dateString) return '未知';
    const date = new Date(dateString);
    return date.toLocaleString('zh-CN');
}
