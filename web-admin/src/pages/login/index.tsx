import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { Button, Form, Input, message } from 'antd';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getInfo, getRouters, login } from '@/api/auth';
import brandBg from '@/assets/login-bg.jpg';
import { useUserStore } from '@/store/user';
import { clearTokens, setTokens } from '@/utils/auth';

interface LoginValues {
  username: string;
  password: string;
}

/**
 * 登录页样式。
 * <p>组件级内联，前缀统一 login-，不影响其它页面。左侧品牌区在 960px 以下隐藏，
 * 小屏直接退化为居中的单卡片。</p>
 */
const styles = `
.login-page {
  display: flex;
  min-height: 100vh;
  background: #f4f7fc;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

/* ========== 左侧图片区 ========== */
.login-brand {
  position: relative;
  flex: 1.1;
  overflow: hidden;
  background: #071a36;
}
.brand-photo {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
}
/* 左缘轻微压暗，靠近表单一侧淡出到页面底色，避免生硬的分界线 */
.login-brand::after {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(115deg, rgba(3, 12, 30, 0.42) 0%, rgba(3, 12, 30, 0.08) 46%, rgba(3, 12, 30, 0) 72%),
    linear-gradient(90deg, rgba(244, 247, 252, 0) 87%, rgba(244, 247, 252, 0.8) 100%);
}

/* ========== 右侧表单区 ========== */
.login-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}
.login-card {
  width: 100%;
  max-width: 400px;
  padding: 44px 40px 36px;
  background: #fff;
  border-radius: 18px;
  box-shadow: 0 24px 64px rgba(15, 23, 42, 0.08), 0 2px 8px rgba(15, 23, 42, 0.04);
}
.login-card h1 {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 600;
  color: #0f172a;
}
.login-sub {
  margin: 0 0 32px;
  font-size: 13px;
  color: #94a3b8;
}
.login-card .ant-form-item {
  margin-bottom: 18px;
}
.login-card .ant-input-affix-wrapper {
  height: 46px;
  padding: 0 14px;
  border-radius: 10px;
  background: #f8fafc;
  border-color: #e6ebf2;
}
.login-card .ant-input-affix-wrapper:hover,
.login-card .ant-input-affix-wrapper-focused {
  background: #fff;
  border-color: #1a4fd6;
  box-shadow: 0 0 0 3px rgba(26, 79, 214, 0.08);
}
.login-card .ant-input {
  background: transparent;
  font-size: 14px;
}
.field-icon {
  color: #b6c2d4;
  margin-right: 2px;
}
.login-btn {
  height: 46px;
  margin-top: 8px;
  font-size: 15px;
  letter-spacing: 4px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(135deg, #2563eb 0%, #1a4fd6 100%);
  box-shadow: 0 10px 22px rgba(37, 99, 235, 0.26);
}
.login-btn:hover {
  background: linear-gradient(135deg, #1d4ed8 0%, #163fb0 100%) !important;
  box-shadow: 0 12px 26px rgba(37, 99, 235, 0.34);
}
.login-hint {
  margin: 20px 0 0;
  padding: 8px 12px;
  font-size: 12px;
  color: #64748b;
  text-align: center;
  background: #f1f5f9;
  border-radius: 8px;
}
.login-footer {
  margin-top: 28px;
  font-size: 12px;
  color: #b6c2d4;
}

/* ========== 小屏 ========== */
@media (max-width: 960px) {
  .login-brand { display: none; }
  .login-page {
    background: linear-gradient(160deg, #eef4ff 0%, #f7f9fc 100%);
  }
  .login-card {
    padding: 32px 24px 28px;
    box-shadow: 0 12px 40px rgba(15, 23, 42, 0.06);
  }
}
`;

export default function LoginPage() {
  const navigate = useNavigate();
  const setUser = useUserStore((state) => state.setUser);
  const setRouters = useUserStore((state) => state.setRouters);
  const [submitting, setSubmitting] = useState(false);

  const handleFinish = async (values: LoginValues) => {
    setSubmitting(true);
    try {
      const result = await login(values);
      setTokens(result.accessToken, result.refreshToken);
      // 登录后一次性拉齐用户信息与可访问菜单，路由与侧边栏都由路由树生成
      const [info, routers] = await Promise.all([getInfo(), getRouters()]);
      setUser(info);
      setRouters(routers);
      message.success('登录成功');
      navigate('/dashboard', { replace: true });
    } catch {
      // 失败时清掉可能已写入的半截凭证，避免停在"有 token 但无权限"的中间态
      clearTokens();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <style>{styles}</style>

      <aside className="login-brand" aria-hidden="true">
        <img className="brand-photo" src={brandBg} alt="" />
      </aside>

      <main className="login-panel">
        <div className="login-card">
          <h1>欢迎登录</h1>
          <p className="login-sub">请使用企业账号登录管理后台</p>

          <Form layout="vertical" size="large" requiredMark={false} onFinish={handleFinish}>
            <Form.Item name="username" rules={[{ required: true, message: '请输入账号' }]}>
              <Input
                prefix={<UserOutlined className="field-icon" />}
                placeholder="账号"
                autoComplete="username"
                allowClear
              />
            </Form.Item>
            <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }]}>
              <Input.Password
                prefix={<LockOutlined className="field-icon" />}
                placeholder="密码"
                autoComplete="current-password"
              />
            </Form.Item>
            <Button
              type="primary"
              htmlType="submit"
              block
              loading={submitting}
              className="login-btn"
            >
              登 录
            </Button>
          </Form>

          {import.meta.env.DEV && <p className="login-hint">开发环境默认账号 admin / admin123</p>}
        </div>
        <footer className="login-footer">© 2026 企业内部管理系统</footer>
      </main>
    </div>
  );
}
