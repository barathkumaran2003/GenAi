import { useEffect, useRef, useState } from "react";
import {
  BrowserRouter,
  Navigate,
  Route,
  Routes,
  useNavigate,
} from "react-router-dom";
import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import {
  BarChart3,
  Brain,
  Archive,
  ChevronLeft,
  Copy,
  Database,
  Download,
  Edit3,
  Menu,
  MessageSquarePlus,
  Moon,
  Paperclip,
  Pin,
  Plus,
  Search,
  Send,
  Settings as SettingsIcon,
  Sun,
  Trash2,
} from "lucide-react";
import { api } from "./api";
import "./index.css";

type Message = {
  id: string;
  role: "user" | "assistant";
  content: string;
  createdAt: string;
};
type Conversation = {
  id: string;
  title: string;
  pinned: boolean;
  status: string;
  updatedAt: string;
};
type Memory = {
  id: string;
  memoryKey: string;
  memoryValue: string;
  memoryType: string;
  pinned: boolean;
  active: boolean;
};

function Login() {
  const [mode, setMode] = useState<"login" | "register" | "forgot" | "reset">("login"),
    [name, setName] = useState(""),
    [email, setEmail] = useState(""),
    [password, setPassword] = useState(""),
    [resetToken, setResetToken] = useState(""),
    [notice, setNotice] = useState(""),
    [error, setError] = useState("");
  const navigate = useNavigate();
  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setError("");
    setNotice("");
    try {
      if (mode === "forgot") {
        await api.post("/api/v1/auth/forgot-password", { email });
        setNotice("If an account exists for this email, password reset instructions will be sent.");
        return;
      }
      if (mode === "reset") {
        await api.post("/api/v1/auth/reset-password", { token: resetToken, password });
        setNotice("Password updated. Sign in with your new password.");
        setMode("login");
        return;
      }
      const path =
        mode === "login" ? "/api/v1/auth/login" : "/api/v1/auth/register";
      const body =
        mode === "login" ? { email, password } : { name, email, password };
      const { data } = await api.post(path, body);
      localStorage.setItem("memoryai_access", data.accessToken);
      localStorage.setItem("memoryai_refresh", data.refreshToken);
      navigate("/");
    } catch (e: any) {
      setError(e.response?.data?.error || "Unable to authenticate");
    }
  }
  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="brand">
          <div className="brand-mark">M</div>
          <b>MemoryAI</b>
        </div>
        <h1>
          {mode === "login" && "Welcome back"}
          {mode === "register" && "Create your account"}
          {mode === "forgot" && "Forgot password"}
          {mode === "reset" && "Reset password"}
        </h1>
        <p className="muted">
          {mode === "login" && "Sign in to continue your conversations."}
          {mode === "register" && "Start a private, memory-enabled workspace."}
          {mode === "forgot" && "Enter your email to request a reset."}
          {mode === "reset" && "Enter your reset token and a new password."}
        </p>
        {error && <div className="error">{error}</div>}
        {notice && <div className="notice">{notice}</div>}
        <form onSubmit={submit}>
          {mode === "register" && (
            <label>
              Name
              <input
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
              />
            </label>
          )}
          <label>
            Email
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </label>
          {mode === "reset" && (
            <label>
              Reset token
              <input
                value={resetToken}
                onChange={(e) => setResetToken(e.target.value)}
                required
              />
            </label>
          )}
          {(mode === "login" || mode === "register" || mode === "reset") && (
            <label>
              Password
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                minLength={6}
              />
            </label>
          )}
          <button className="primary" type="submit">
            {mode === "login" && "Sign in"}
            {mode === "register" && "Create account"}
            {mode === "forgot" && "Send reset request"}
            {mode === "reset" && "Update password"}
          </button>
        </form>
        {mode === "login" && (
          <>
            <button className="link" onClick={() => setMode("register")}>
              New to MemoryAI? Create an account
            </button>
            <button className="link" onClick={() => setMode("forgot")}>
              Forgot password?
            </button>
          </>
        )}
        {(mode === "register" || mode === "forgot" || mode === "reset") && (
          <button className="link" onClick={() => setMode("login")}>
            Back to sign in
          </button>
        )}
      </section>
    </main>
  );
}

function Shell() {
  const [conversations, setConversations] = useState<Conversation[]>([]),
    [activeId, setActiveId] = useState<string>(),
    [messages, setMessages] = useState<Message[]>([]),
    [input, setInput] = useState("");
  const [loading, setLoading] = useState(false),
    [collapsed, setCollapsed] = useState(false),
    [page, setPage] = useState("chat"),
    [memories, setMemories] = useState<Memory[]>([]),
    [documents, setDocuments] = useState<any[]>([]),
    [conversationQuery, setConversationQuery] = useState(""),
    [memoryQuery, setMemoryQuery] = useState(""),
    [documentQuery, setDocumentQuery] = useState("");
  const [theme, setTheme] = useState(
      localStorage.getItem("memoryai_theme") || "dark",
    ),
    endRef = useRef<HTMLDivElement>(null);
  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    localStorage.setItem("memoryai_theme", theme);
  }, [theme]);
  useEffect(() => {
    loadConversations();
    loadMemories();
    loadDocuments();
  }, []);
  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, loading]);
  async function loadConversations() {
    const { data } = await api.get("/api/v1/conversations?size=100");
    setConversations(data.content);
  }
  async function loadMemories() {
    const { data } = await api.get("/api/v1/memory?size=100");
    setMemories(data.content);
  }
  async function loadDocuments() {
    const { data } = await api.get("/api/v1/documents?size=100");
    setDocuments(data.content);
  }
  async function openConversation(id: string) {
    setActiveId(id);
    setPage("chat");
    const { data } = await api.get(
      `/api/v1/conversations/${id}/messages?size=100`,
    );
    setMessages(data.content);
  }
  function newConversation() {
    setActiveId(undefined);
    setMessages([]);
    setPage("chat");
  }
  async function send(e: React.FormEvent) {
    e.preventDefault();
    if (!input.trim() || loading) return;
    const text = input.trim();
    setInput("");
    setMessages((v) => [
      ...v,
      {
        id: crypto.randomUUID(),
        role: "user",
        content: text,
        createdAt: new Date().toISOString(),
      },
    ]);
    setLoading(true);
    try {
      const { data } = await api.post("/api/v1/chat/send", {
        conversationId: activeId,
        message: text,
        stream: true,
        attachments: [],
      });
      setActiveId(data.conversationId);
      setMessages((v) => [
        ...v,
        {
          id: data.messageId,
          role: "assistant",
          content: data.content,
          createdAt: data.createdAt,
        },
      ]);
      await loadConversations();
      await loadMemories();
    } catch (e: any) {
      setMessages((v) => [
        ...v,
        {
          id: crypto.randomUUID(),
          role: "assistant",
          content: `I couldn’t complete that request: ${e.response?.data?.error || e.message}`,
          createdAt: new Date().toISOString(),
        },
      ]);
    } finally {
      setLoading(false);
    }
  }
  async function deleteConversation(id: string) {
    await api.delete(`/api/v1/conversations/${id}`);
    if (activeId === id) newConversation();
    await loadConversations();
  }
  async function searchConversations(query: string) {
    setConversationQuery(query);
    if (!query.trim()) {
      await loadConversations();
      return;
    }
    const { data } = await api.get(
      `/api/v1/conversations/search?q=${encodeURIComponent(query)}&size=100`,
    );
    setConversations(data.content);
  }
  async function renameConversation(id: string) {
    const title = window.prompt("Rename conversation");
    if (!title?.trim()) return;
    await api.put(`/api/v1/conversations/${id}`, { title: title.trim() });
    await loadConversations();
  }
  async function archiveConversation(id: string) {
    await api.post(`/api/v1/conversations/${id}/archive`);
    if (activeId === id) newConversation();
    await loadConversations();
  }
  async function exportConversation(id: string) {
    const conversation = conversations.find((item) => item.id === id);
    const { data } = await api.get(
      `/api/v1/conversations/${id}/messages?size=1000`,
    );
    const text = (data.content as Message[])
      .map((message) => `${message.role.toUpperCase()}: ${message.content}`)
      .join("\n\n");
    const blob = new Blob([text], { type: "text/plain;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `${conversation?.title || "conversation"}.txt`;
    link.click();
    URL.revokeObjectURL(url);
  }
  async function editMessage(message: Message) {
    const content = window.prompt("Edit message", message.content);
    if (content == null || !content.trim()) return;
    await api.put(`/api/v1/chat/messages/${message.id}`, { content: content.trim() });
    setMessages((items) =>
      items.map((item) =>
        item.id === message.id ? { ...item, content: content.trim() } : item,
      ),
    );
  }
  async function deleteMessage(messageId: string) {
    await api.delete(`/api/v1/chat/messages/${messageId}`);
    setMessages((items) => items.filter((item) => item.id !== messageId));
  }
  async function regenerateMessage(messageId: string) {
    setLoading(true);
    try {
      const { data } = await api.post(`/api/v1/chat/regenerate/${messageId}`);
      setMessages((items) => [
        ...items,
        {
          id: data.messageId,
          role: "assistant",
          content: data.content,
          createdAt: data.createdAt,
        },
      ]);
    } finally {
      setLoading(false);
    }
  }
  async function stopResponse() {
    await api.post("/api/v1/chat/stop");
  }
  async function upload(file: File) {
    const form = new FormData();
    form.append("file", file);
    await api.post("/api/v1/documents/upload", form);
    await loadDocuments();
  }
  async function searchMemories(query: string) {
    setMemoryQuery(query);
    if (!query.trim()) {
      await loadMemories();
      return;
    }
    const { data } = await api.post(
      `/api/v1/memory/search?q=${encodeURIComponent(query)}&size=100`,
    );
    setMemories(data.content);
  }
  async function createMemory() {
    const memoryValue = window.prompt("Memory value");
    if (!memoryValue?.trim()) return;
    await api.post("/api/v1/memory", {
      memoryKey: "fact",
      memoryValue: memoryValue.trim(),
      memoryType: "IMPORTANT_FACT",
    });
    await loadMemories();
  }
  async function editMemory(memory: Memory) {
    const memoryValue = window.prompt("Edit memory", memory.memoryValue);
    if (memoryValue == null || !memoryValue.trim()) return;
    await api.put(`/api/v1/memory/${memory.id}`, {
      memoryKey: memory.memoryKey,
      memoryValue: memoryValue.trim(),
      memoryType: memory.memoryType,
    });
    await loadMemories();
  }
  async function pinMemory(id: string) {
    await api.post(`/api/v1/memory/${id}/pin`);
    await loadMemories();
  }
  async function clearMemories() {
    if (!window.confirm("Clear all active memories?")) return;
    await api.delete("/api/v1/memory");
    await loadMemories();
  }
  async function searchDocuments(query: string) {
    setDocumentQuery(query);
    if (!query.trim()) {
      await loadDocuments();
      return;
    }
    const { data } = await api.post(
      `/api/v1/documents/search?q=${encodeURIComponent(query)}&size=100`,
    );
    setDocuments(data.content);
  }
  function logout() {
    const refreshToken = localStorage.getItem("memoryai_refresh");
    if (refreshToken) {
      api.post("/api/v1/auth/logout", { refreshToken }).catch(() => undefined);
    }
    localStorage.removeItem("memoryai_access");
    localStorage.removeItem("memoryai_refresh");
    window.location.href = "/login";
  }
  return (
    <div className="app-shell">
      <aside className={collapsed ? "sidebar collapsed" : "sidebar"}>
        <div className="sidebar-head">
          <div className="brand">
            <div className="brand-mark">M</div>
            {!collapsed && <b>MemoryAI</b>}
          </div>
          <button
            className="icon-button"
            onClick={() => setCollapsed((v) => !v)}
          >
            <ChevronLeft size={18} />
          </button>
        </div>
        <button className="new-chat" onClick={newConversation}>
          <Plus size={18} />
          {!collapsed && "New chat"}
        </button>
        {!collapsed && (
          <nav>
            <button
              className={page === "chat" ? "nav active" : "nav"}
              onClick={() => setPage("chat")}
            >
              <MessageSquarePlus size={17} />
              Chat
            </button>
            <button
              className={page === "memory" ? "nav active" : "nav"}
              onClick={() => setPage("memory")}
            >
              <Brain size={17} />
              Memories <span>{memories.length}</span>
            </button>
            <button
              className={page === "documents" ? "nav active" : "nav"}
              onClick={() => setPage("documents")}
            >
              <Database size={17} />
              Documents
            </button>
            <button
              className={page === "analytics" ? "nav active" : "nav"}
              onClick={() => setPage("analytics")}
            >
              <BarChart3 size={17} />
              Analytics
            </button>
            <button
              className={page === "settings" ? "nav active" : "nav"}
              onClick={() => setPage("settings")}
            >
              <SettingsIcon size={17} />
              Settings
            </button>
          </nav>
        )}{" "}
        {!collapsed && (
          <>
            <label className="conversation-search">
              <Search size={14} />
              <input
                value={conversationQuery}
                onChange={(e) => searchConversations(e.target.value)}
                placeholder="Search conversations"
              />
            </label>
            <div className="conversation-list">
              {conversations.map((c) => (
                <div
                  className={
                    c.id === activeId ? "conversation active" : "conversation"
                  }
                  key={c.id}
                >
                  <button onClick={() => openConversation(c.id)}>
                    {c.title}
                  </button>
                  <button
                    className="conversation-action"
                    title="Rename"
                    onClick={() => renameConversation(c.id)}
                  >
                    <Edit3 size={13} />
                  </button>
                  <button
                    className="conversation-action"
                    title="Archive"
                    onClick={() => archiveConversation(c.id)}
                  >
                    <Archive size={13} />
                  </button>
                  <button
                    className="conversation-action"
                    title="Export"
                    onClick={() => exportConversation(c.id)}
                  >
                    <Download size={13} />
                  </button>
                  <button
                    className="delete"
                    title="Delete"
                    onClick={() => deleteConversation(c.id)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </div>
          </>
        )}
        <div className="sidebar-foot">
          <button
            className="icon-button"
            onClick={() => setTheme(theme === "dark" ? "light" : "dark")}
          >
            {theme === "dark" ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <button className="avatar" onClick={logout}>
            U
          </button>
        </div>
      </aside>
      <main className="main">
        {page === "chat" && (
          <section className="chat-page">
            <header className="topbar">
              <button
                className="mobile-menu"
                onClick={() => setCollapsed((v) => !v)}
              >
                <Menu size={20} />
              </button>
              <span>{activeId ? "Conversation" : "New conversation"}</span>
              <span className="status-dot">Online</span>
            </header>
            <div className="messages">
              {messages.length === 0 && (
                <div className="empty">
                  <div className="empty-mark">M</div>
                  <h1>What can I help you remember?</h1>
                  <p>
                    Ask questions, explore ideas, or add context for future
                    conversations.
                  </p>
                  <div className="suggestions">
                    <button onClick={() => setInput("Help me plan a project")}>
                      Plan a project
                    </button>
                    <button
                      onClick={() => setInput("What should I learn next?")}
                    >
                      Learning roadmap
                    </button>
                    <button
                      onClick={() => setInput("Summarize my current goals")}
                    >
                      Review my goals
                    </button>
                  </div>
                </div>
              )}
              {messages.map((m) => (
                <article
                  className={
                    m.role === "user" ? "message user" : "message assistant"
                  }
                  key={m.id}
                >
                  {m.role === "assistant" && <div className="mini-mark">M</div>}
                  <div className="message-body">
                    <ReactMarkdown remarkPlugins={[remarkGfm]}>
                      {m.content}
                    </ReactMarkdown>
                    <div className="message-actions">
                      <button
                        className="copy"
                        onClick={() => navigator.clipboard.writeText(m.content)}
                      >
                        <Copy size={14} />
                        Copy
                      </button>
                      <button
                        className="copy"
                        onClick={() => editMessage(m)}
                      >
                        <Edit3 size={14} />
                        Edit
                      </button>
                      {m.role === "assistant" && (
                        <button
                          className="copy"
                          onClick={() => regenerateMessage(m.id)}
                        >
                          Regenerate
                        </button>
                      )}
                      <button
                        className="copy"
                        onClick={() => deleteMessage(m.id)}
                      >
                        <Trash2 size={14} />
                        Delete
                      </button>
                    </div>
                  </div>
                </article>
              ))}
              {loading && (
                <article className="message assistant">
                  <div className="mini-mark">M</div>
                  <div className="typing">
                    <i />
                    <i />
                    <i />
                  </div>
                </article>
              )}
              <div ref={endRef} />
            </div>
            <form className="composer" onSubmit={send}>
              <label className="attach">
                <Paperclip size={18} />
                <input
                  type="file"
                  onChange={(e) =>
                    e.target.files?.[0] && upload(e.target.files[0])
                  }
                />
              </label>
              <textarea
                value={input}
                onChange={(e) => setInput(e.target.value)}
                placeholder="Message MemoryAI..."
                onKeyDown={(e) => {
                  if (e.key === "Enter" && !e.shiftKey) {
                    e.preventDefault();
                    send(e as any);
                  }
                }}
              />
              {loading && (
                <button
                  type="button"
                  className="stop"
                  onClick={stopResponse}
                  title="Stop response"
                >
                  Stop
                </button>
              )}
              <button className="send" disabled={!input.trim() || loading}>
                <Send size={18} />
              </button>
            </form>
          </section>
        )}{" "}
        {page === "memory" && (
          <section className="page">
            <header>
              <h1>Memories</h1>
              <div className="page-actions">
                <label className="search-field">
                  <Search size={15} />
                  <input
                    value={memoryQuery}
                    onChange={(e) => searchMemories(e.target.value)}
                    placeholder="Search memories"
                  />
                </label>
                <button className="primary compact" onClick={createMemory}>
                  <Plus size={15} /> Add
                </button>
                <button className="secondary compact" onClick={clearMemories}>
                  Clear all
                </button>
              </div>
            </header>
            <div className="cards">
              {memories.map((m) => (
                <article className="card" key={m.id}>
                  <div className="card-icon">
                    <Brain size={18} />
                  </div>
                  <div>
                    <span className="tag">{m.memoryType}</span>
                    <h3>{m.memoryValue}</h3>
                    <p>{m.memoryKey}</p>
                  </div>
                  <div className="card-actions">
                    <button
                      className={m.pinned ? "icon-button pinned" : "icon-button"}
                      title="Pin"
                      onClick={() => pinMemory(m.id)}
                    >
                      <Pin size={16} />
                    </button>
                    <button
                      className="icon-button"
                      title="Edit"
                      onClick={() => editMemory(m)}
                    >
                      <Edit3 size={16} />
                    </button>
                    <button
                      className="icon-button"
                      title="Delete"
                      onClick={async () => {
                        await api.delete(`/api/v1/memory/${m.id}`);
                        await loadMemories();
                      }}
                    >
                      <Trash2 size={16} />
                    </button>
                  </div>
                </article>
              ))}
            </div>
          </section>
        )}{" "}
        {page === "documents" && (
          <section className="page">
            <header>
              <h1>Documents</h1>
              <div className="page-actions">
                <label className="search-field">
                  <Search size={15} />
                  <input
                    value={documentQuery}
                    onChange={(e) => searchDocuments(e.target.value)}
                    placeholder="Search documents"
                  />
                </label>
                <label className="primary upload-button">
                  <Plus size={16} />
                  Upload
                  <input
                    type="file"
                    hidden
                    onChange={(e) =>
                      e.target.files?.[0] && upload(e.target.files[0])
                    }
                  />
                </label>
              </div>
            </header>
            <div className="cards">
              {documents.map((d) => (
                <article className="card" key={d.id}>
                  <div className="card-icon">
                    <Database size={18} />
                  </div>
                  <div>
                    <h3>{d.fileName}</h3>
                    <p>{d.status}</p>
                  </div>
                  <button
                    className="icon-button"
                    onClick={async () => {
                      await api.delete(`/api/v1/documents/${d.id}`);
                      await loadDocuments();
                    }}
                  >
                    <Trash2 size={16} />
                  </button>
                </article>
              ))}
            </div>
          </section>
        )}{" "}
        {page === "analytics" && <Analytics />}
        {page === "settings" && <Settings theme={theme} setTheme={setTheme} />}
      </main>
    </div>
  );
}
function Analytics() {
  const [data, setData] = useState<any>(null);
  const [tokens, setTokens] = useState<any>(null);
  const [performance, setPerformance] = useState<any>(null);
  useEffect(() => {
    Promise.allSettled([
      api.get("/api/v1/analytics/usage"),
      api.get("/api/v1/analytics/tokens"),
      api.get("/api/v1/analytics/performance"),
    ]).then(([usage, tokenResult, performanceResult]) => {
      setData(
        usage.status === "fulfilled"
          ? usage.value.data
          : { conversations: 0, memories: 0, messages: 0 },
      );
      setTokens(tokenResult.status === "fulfilled" ? tokenResult.value.data : {});
      setPerformance(
        performanceResult.status === "fulfilled"
          ? performanceResult.value.data
          : {},
      );
    });
  }, []);
  return (
    <section className="page">
      <header>
        <h1>Analytics</h1>
        <p>Usage overview</p>
      </header>
      <div className="stats">
        {["conversations", "memories", "messages"].map((k) => (
          <article className="stat" key={k}>
            <span>{k}</span>
            <strong>{data?.[k] || 0}</strong>
          </article>
        ))}
      </div>
      <div className="stats secondary-stats">
        {Object.entries(tokens || {}).map(([key, value]) => (
          <article className="stat" key={key}>
            <span>{key}</span>
            <strong>{String(value)}</strong>
          </article>
        ))}
        {Object.entries(performance || {}).map(([key, value]) => (
          <article className="stat" key={key}>
            <span>{key}</span>
            <strong>{String(value)}</strong>
          </article>
        ))}
      </div>
    </section>
  );
}
function Settings({
  theme,
  setTheme,
}: {
  theme: string;
  setTheme: (v: string) => void;
}) {
  const [profile, setProfile] = useState<any>(null);
  const [memoryEnabled, setMemoryEnabled] = useState(true);
  const [personalizationEnabled, setPersonalizationEnabled] = useState(true);
  const [feedback, setFeedback] = useState("");
  const [saved, setSaved] = useState("");

  useEffect(() => {
    api
      .get("/api/v1/settings")
      .then(({ data }) => {
        setProfile(data);
        setMemoryEnabled(data.memoryEnabled !== false);
        setPersonalizationEnabled(data.personalizationEnabled !== false);
      })
      .catch(() => setProfile({ name: "", email: "" }));
  }, []);

  async function saveSettings() {
    await api.put("/api/v1/settings", {
      theme,
      language: "en",
      memoryEnabled,
      personalizationEnabled,
      responseStyle: "balanced",
    });
    await api.put("/api/v1/memory/settings", {
      memoryEnabled,
      topK: 8,
      maximumMemoryTokens: 1200,
    });
    setSaved("Settings saved");
  }
  async function submitFeedback(e: React.FormEvent) {
    e.preventDefault();
    if (!feedback.trim()) return;
    await api.post("/api/v1/feedback", {
      rating: 5,
      category: "general",
      comment: feedback.trim(),
    });
    setFeedback("");
    setSaved("Feedback submitted");
  }

  return (
    <section className="page">
      <header>
        <h1>Settings</h1>
        <p>Personalize your workspace</p>
      </header>
      <div className="settings-grid">
        <article className="setting">
          <h3>Appearance</h3>
          <div className="segmented">
            <button
              className={theme === "light" ? "selected" : ""}
              onClick={() => setTheme("light")}
            >
              Light
            </button>
            <button
              className={theme === "dark" ? "selected" : ""}
              onClick={() => setTheme("dark")}
            >
              Dark
            </button>
          </div>
        </article>
        <article className="setting">
          <h3>Memory</h3>
          <p>Use stored memories during future responses.</p>
          <button
            className={memoryEnabled ? "primary" : "secondary"}
            onClick={() => setMemoryEnabled((value) => !value)}
          >
            {memoryEnabled ? "Enabled" : "Disabled"}
          </button>
        </article>
        <article className="setting">
          <h3>Personalization</h3>
          <p>Personalize answers with profile and memory context.</p>
          <button
            className={personalizationEnabled ? "primary" : "secondary"}
            onClick={() =>
              setPersonalizationEnabled((value) => !value)
            }
          >
            {personalizationEnabled ? "Enabled" : "Disabled"}
          </button>
        </article>
        <article className="setting">
          <h3>Profile</h3>
          <p>{profile?.name || "MemoryAI user"}</p>
          <p className="muted">{profile?.email || ""}</p>
        </article>
        <article className="setting feedback-setting">
          <h3>Feedback</h3>
          <form onSubmit={submitFeedback}>
            <textarea
              value={feedback}
              onChange={(e) => setFeedback(e.target.value)}
              placeholder="Share feedback..."
            />
            <button className="primary" type="submit">Submit</button>
          </form>
        </article>
      </div>
      <div className="settings-footer">
        {saved && <span className="notice-inline">{saved}</span>}
        <button className="primary" onClick={saveSettings}>Save settings</button>
      </div>
    </section>
  );
}
export default function App() {
  const authenticated = !!localStorage.getItem("memoryai_access");
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route
          path="/"
          element={authenticated ? <Shell /> : <Navigate to="/login" />}
        />
        <Route
          path="*"
          element={<Navigate to={authenticated ? "/" : "/login"} />}
        />
      </Routes>
    </BrowserRouter>
  );
}
