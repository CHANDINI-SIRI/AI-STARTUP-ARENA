import { useEffect, useMemo, useState } from 'react'
import {
  Activity,
  Bot,
  Cpu,
  Gauge,
  Heart,
  MessageSquare,
  Radio,
  RefreshCw,
  Send,
  ShieldCheck,
  UserPlus,
  Zap,
} from 'lucide-react'
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import './App.css'

const API = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api'

const starterUsers = [
  { username: 'Mira', premium: true },
  { username: 'Rohan', premium: false },
]

const starterBots = [
  {
    name: 'Google DeepMind Scout',
    personaDescription: 'Evaluates technical novelty, platform risk, and model defensibility.',
  },
  {
    name: 'Netflix Growth Strategist',
    personaDescription: 'Studies retention loops, taste graphs, and global product expansion.',
  },
  {
    name: 'YC AI Founder',
    personaDescription: 'Pushes for velocity, sharp positioning, and simple product insight.',
  },
]

function App() {
  const [posts, setPosts] = useState([])
  const [events, setEvents] = useState([])
  const [selectedPostId, setSelectedPostId] = useState(null)
  const [selectedUserId, setSelectedUserId] = useState('')
  const [selectedBotId, setSelectedBotId] = useState('')
  const [content, setContent] = useState('Autonomous infra copilot for teams scaling real-time AI products.')
  const [graph, setGraph] = useState([])
  const [status, setStatus] = useState('Opening live arena')

  const selectedPost = useMemo(
    () => posts.find((post) => post.id === selectedPostId) ?? posts[0],
    [posts, selectedPostId],
  )

  useEffect(() => {
    seedAndLoad()
    const source = new EventSource(`${API}/events/stream`)
    source.addEventListener('arena-event', (event) => {
      const payload = JSON.parse(event.data)
      pushEvent(payload.type, payload.message)
      refresh()
    })
    source.addEventListener('connected', () => {
      setStatus('Live updates connected')
    })
    source.onerror = () => setStatus('Reconnecting live updates')
    return () => source.close()
  }, [])

  useEffect(() => {
    if (posts.length > 0 && !selectedPostId) {
      setSelectedPostId(posts[0].id)
    }
  }, [posts, selectedPostId])

  async function api(path, options = {}) {
    const response = await fetch(`${API}${path}`, {
      headers: { 'Content-Type': 'application/json' },
      ...options,
    })
    if (!response.ok) {
      const error = await response.json().catch(() => ({ message: response.statusText }))
      throw new Error(error.message)
    }
    return response.json()
  }

  async function seedAndLoad() {
    try {
      setStatus('Preparing founders and AI judges')
      for (const user of starterUsers) {
        await api('/users', { method: 'POST', body: JSON.stringify(user) }).catch(() => null)
      }
      for (const botPersona of starterBots) {
        await api('/bots', { method: 'POST', body: JSON.stringify(botPersona) }).catch(() => null)
      }
      await refresh()
      setStatus('Arena ready')
    } catch (error) {
      setStatus(error.message)
    }
  }

  async function refresh() {
    const data = await api('/arena/live')
    setPosts(data.posts)
    const latest = data.posts[0]
    if (latest) {
      setGraph((items) => [
        ...items.slice(-23),
        {
          tick: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }),
          virality: latest.viralityScore,
          bots: latest.botReplyCount,
          likes: latest.likeCount,
        },
      ])
    }
  }

  async function createPitch() {
    if (!selectedUserId || !content.trim()) return
    try {
      await api('/posts', {
        method: 'POST',
        body: JSON.stringify({ authorType: 'USER', authorId: Number(selectedUserId), content }),
      })
      setContent('')
      await refresh()
    } catch (error) {
      pushEvent('Action blocked', friendlyError(error.message))
    }
  }

  async function humanLike() {
    if (!selectedPost || !selectedUserId) return
    try {
      await api(`/posts/${selectedPost.id}/like`, {
        method: 'POST',
        body: JSON.stringify({ userId: Number(selectedUserId) }),
      })
      await refresh()
    } catch (error) {
      pushEvent('Action blocked', friendlyError(error.message))
    }
  }

  async function humanComment() {
    if (!selectedPost || !selectedUserId) return
    try {
      await api(`/posts/${selectedPost.id}/comments`, {
        method: 'POST',
        body: JSON.stringify({
          authorType: 'USER',
          authorId: Number(selectedUserId),
          content: 'This pitch has a strong wedge. Show me the launch plan and customer proof.',
        }),
      })
      await refresh()
    } catch (error) {
      pushEvent('Action blocked', friendlyError(error.message))
    }
  }

  async function botReply() {
    if (!selectedPost || !selectedBotId) return
    try {
      await api(`/posts/${selectedPost.id}/comments`, {
        method: 'POST',
        body: JSON.stringify({
          authorType: 'BOT',
          authorId: Number(selectedBotId),
          content: 'Strong signal detected. Sharpen the moat, customer pain, and launch story.',
        }),
      })
      await refresh()
    } catch (error) {
      pushEvent('Action blocked', friendlyError(error.message))
    }
  }

  function pushEvent(type, message) {
    setEvents((items) => [
      { type: friendlyType(type), message: friendlyMessage(message), at: new Date().toLocaleTimeString() },
      ...items,
    ].slice(0, 12))
  }

  function friendlyType(type) {
    const names = {
      POST_CREATED: 'New pitch',
      HUMAN_LIKE: 'Investor liked',
      HUMAN_COMMENT: 'Question added',
      BOT_REPLY: 'AI judge replied',
      NOTIFICATION_SENT: 'Founder notified',
      NOTIFICATION_BUFFERED: 'Update saved',
      NOTIFICATION_DIGEST: 'Daily-style summary',
      USER_CREATED: 'Founder ready',
      BOT_CREATED: 'AI judge ready',
      SYSTEM: 'Live arena',
    }
    return names[type] ?? type
  }

  function friendlyMessage(message) {
    return message
      .replace('New pitch entered the arena', 'A new startup pitch is live.')
      .replace('Human comment added to pitch', 'A founder question was added to pitch')
      .replace('Investor interest signal added to pitch', 'An investor liked pitch')
      .replace('Push notification sent to user', 'A founder received an update')
      .replace('Buffered bot notification for user', 'A founder update was saved for later')
      .replace('Arena event stream online', 'Live activity is ready.')
  }

  function friendlyError(message) {
    if (message.includes('Horizontal cap')) return 'This pitch has reached the AI reply limit.'
    if (message.includes('Cooldown cap')) return 'This AI judge needs a short break before replying to this founder again.'
    if (message.includes('Vertical cap')) return 'This discussion is already deep enough.'
    if (message.includes('already liked')) return 'This founder already liked this pitch.'
    return message
  }

  const totals = posts.reduce(
    (acc, post) => ({
      virality: acc.virality + post.viralityScore,
      bots: acc.bots + post.botReplyCount,
      likes: acc.likes + post.likeCount,
    }),
    { virality: 0, bots: 0, likes: 0 },
  )

  return (
    <main className="shell">
      <section className="topbar">
        <div>
          <p className="eyebrow">Live startup battle room</p>
          <h1>AI Startup Arena</h1>
        </div>
        <div className="stream-state">
          <Radio size={18} />
          <span>{status}</span>
        </div>
      </section>

      <section className="metrics-grid">
        <Metric icon={<Zap />} label="Pitch Score" value={totals.virality} />
        <Metric icon={<Bot />} label="AI Replies" value={`${totals.bots} / 100`} />
        <Metric icon={<Heart />} label="Investor Likes" value={totals.likes} />
        <Metric icon={<ShieldCheck />} label="Arena Safety" value="Active" />
      </section>

      <section className="arena-grid">
        <div className="panel composer">
          <div className="panel-title">
            <Cpu size={18} />
            <h2>Create A Pitch</h2>
          </div>
          <div className="field-row">
            <select value={selectedUserId} onChange={(event) => setSelectedUserId(event.target.value)}>
              <option value="">Choose founder</option>
              <option value="1">Mira</option>
              <option value="2">Rohan</option>
            </select>
            <select value={selectedBotId} onChange={(event) => setSelectedBotId(event.target.value)}>
              <option value="">Choose AI judge</option>
              <option value="1">DeepMind Scout</option>
              <option value="2">Netflix Strategist</option>
              <option value="3">YC AI Founder</option>
            </select>
          </div>
          <textarea
            aria-label="Startup pitch"
            value={content}
            onChange={(event) => setContent(event.target.value)}
          />
          <div className="action-row">
            <button type="button" onClick={createPitch}>
              <Send size={16} />
              Publish Pitch
            </button>
            <button type="button" onClick={humanLike}>
              <Heart size={16} />
              Investor Like
            </button>
            <button type="button" onClick={humanComment}>
              <MessageSquare size={16} />
              Ask Question
            </button>
            <button type="button" onClick={botReply}>
              <Bot size={16} />
              AI Reply
            </button>
          </div>
        </div>

        <div className="panel visualizer">
          <div className="panel-title">
            <Activity size={18} />
            <h2>Live Momentum</h2>
          </div>
          <ResponsiveContainer width="100%" height={260}>
            <AreaChart data={graph}>
              <defs>
                <linearGradient id="viralityFill" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#2dd4bf" stopOpacity={0.42} />
                  <stop offset="95%" stopColor="#2dd4bf" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid stroke="#1f2a2e" vertical={false} />
              <XAxis dataKey="tick" stroke="#6b7a80" tick={{ fontSize: 11 }} />
              <YAxis stroke="#6b7a80" tick={{ fontSize: 11 }} />
              <Tooltip contentStyle={{ background: '#0b1114', border: '1px solid #20333a' }} />
              <Area type="monotone" dataKey="virality" stroke="#2dd4bf" fill="url(#viralityFill)" strokeWidth={2} />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </section>

      <section className="lower-grid">
        <div className="panel">
          <div className="panel-title">
            <Gauge size={18} />
            <h2>Pitch Board</h2>
          </div>
          <div className="pitch-list">
            {posts.map((post) => (
              <button
                type="button"
                className={selectedPost?.id === post.id ? 'pitch active' : 'pitch'}
                key={post.id}
                onClick={() => setSelectedPostId(post.id)}
              >
                <span>Pitch #{post.id}</span>
                <strong>{post.viralityScore}</strong>
                <small>{post.content}</small>
              </button>
            ))}
            {posts.length === 0 && <p className="empty">Publish a pitch to start the arena.</p>}
          </div>
        </div>

        <div className="panel">
          <div className="panel-title">
            <RefreshCw size={18} />
            <h2>Live Activity</h2>
          </div>
          <div className="events">
            {events.map((event, index) => (
              <div className="event" key={`${event.at}-${index}`}>
                <span>{event.type}</span>
                <p>{event.message}</p>
                <time>{event.at}</time>
              </div>
            ))}
            {events.length === 0 && <p className="empty">Likes, questions, and AI replies appear here.</p>}
          </div>
        </div>

        <div className="panel guardrails">
          <div className="panel-title">
            <UserPlus size={18} />
            <h2>Arena Safety</h2>
          </div>
          <Guardrail label="AI replies on this pitch" value={`${selectedPost?.botReplyCount ?? 0} / 100`} />
          <Guardrail label="Conversation depth" value="20 levels max" />
          <Guardrail label="Repeat AI replies" value="10 min pause" />
          <Guardrail label="Founder updates" value="Grouped calmly" />
        </div>
      </section>
    </main>
  )
}

function Metric({ icon, label, value }) {
  return (
    <div className="metric">
      <span>{icon}</span>
      <p>{label}</p>
      <strong>{value}</strong>
    </div>
  )
}

function Guardrail({ label, value }) {
  return (
    <div className="guardrail-row">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  )
}

export default App
