import { useEffect, useState } from 'react'
import Button from './Button.jsx'
import Card from './Card.jsx'
import {
  createChatSession,
  fetchChatMessages,
  fetchChatSessions,
  sendChatMessage,
} from '../api/nomismaApi.js'
import { formatTimestamp } from '../utils/formatters.js'

function parseInlineMarkdown(text) {
  const parts = []
  let remaining = text
  const pattern = /\*\*([^*]+)\*\*|`([^`]+)`|\*([^*]+)\*/

  while (remaining) {
    const match = remaining.match(pattern)
    if (!match) {
      parts.push(remaining)
      break
    }

    const index = match.index
    if (index > 0) {
      parts.push(remaining.slice(0, index))
    }

    if (match[1]) {
      parts.push(<strong key={parts.length}>{match[1]}</strong>)
    } else if (match[2]) {
      parts.push(<code key={parts.length}>{match[2]}</code>)
    } else if (match[3]) {
      parts.push(<em key={parts.length}>{match[3]}</em>)
    }

    remaining = remaining.slice(index + match[0].length)
  }

  return parts
}

function renderMarkdown(content) {
  const lines = content.split('\n')
  const output = []
  let listItems = []

  const flushList = () => {
    if (!listItems.length) {
      return
    }

    output.push(
      <ul className="markdown-list" key={`list-${output.length}`}>
        {listItems.map((item, itemIndex) => (
          <li key={itemIndex}>{parseInlineMarkdown(item)}</li>
        ))}
      </ul>,
    )
    listItems = []
  }

  lines.forEach((line, index) => {
    const trimmed = line.trim()

    if (!trimmed) {
      flushList()
      output.push(<br key={`br-${index}`} />)
      return
    }

    if (/^[-*]\s+/.test(trimmed)) {
      listItems.push(trimmed.replace(/^[-*]\s+/, ''))
      return
    }

    flushList()
    output.push(
      <p key={`p-${index}`}>{parseInlineMarkdown(trimmed)}</p>,
    )
  })

  flushList()
  return output
}

function ChatPanel({ isAuthenticated, sessionError }) {
  const [composer, setComposer] = useState('')
  const [conversation, setConversation] = useState([])
  const [error, setError] = useState('')
  const [isLoading, setIsLoading] = useState(false)
  const [selectedSessionId, setSelectedSessionId] = useState(null)
  const [sessions, setSessions] = useState([])

  useEffect(() => {
    if (!isAuthenticated) {
      return
    }

    const loadSessions = async () => {
      try {
        const response = await fetchChatSessions()
        setSessions(response)
      } catch (requestError) {
        setError(requestError.message)
      }
    }

    loadSessions()
  }, [isAuthenticated])

  useEffect(() => {
    if (!selectedSessionId || !isAuthenticated) {
      return
    }

    const loadMessages = async () => {
      try {
        const response = await fetchChatMessages(selectedSessionId)
        setConversation(response.messages)
      } catch (requestError) {
        setError(requestError.message)
      }
    }

    loadMessages()
  }, [isAuthenticated, selectedSessionId])

  const handleSubmit = async (event) => {
    event.preventDefault()
    if (!composer.trim()) {
      return
    }

    setIsLoading(true)
    setError('')

    try {
      if (!selectedSessionId) {
        const response = await createChatSession({ message: composer })
        setSelectedSessionId(response.sessionId)
        setSessions((current) => [
          {
            createdAt: response.userMessage.createdAt,
            sessionId: response.sessionId,
            status: 'ACTIVE',
            title: response.title,
            updatedAt: response.assistantMessage.createdAt,
          },
          ...current,
        ])
        setConversation([response.userMessage, response.assistantMessage])
      } else {
        const response = await sendChatMessage(selectedSessionId, { message: composer })
        setConversation((current) => [...current, response.userMessage, response.assistantMessage])
      }

      setComposer('')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setIsLoading(false)
    }
  }

  if (!isAuthenticated) {
    return (
      <div className="drawer-panel">
        <Card title="Chat access">
          <div className="empty-state">
            <strong>Login required</strong>
            <p>Please sign in to use the AI assistant.</p>
            {sessionError ? <p className="feedback feedback--error">{sessionError}</p> : null}
          </div>
        </Card>
      </div>
    )
  }

  return (
    <div className="drawer-panel drawer-panel--chat">
      <Card title="Sessions">
        <div className="session-list">
          {sessions.length ? (
            sessions.map((session) => (
              <button
                className="session-list__item"
                data-selected={selectedSessionId === session.sessionId}
                key={session.sessionId}
                onClick={() => setSelectedSessionId(session.sessionId)}
                type="button"
              >
                <strong>{session.title}</strong>
                <small>{session.status}</small>
              </button>
            ))
          ) : (
            <p className="feedback">No chat sessions yet. Your first message will create one automatically.</p>
          )}
        </div>
      </Card>

      <Card title="Conversation">
        <div className="chat-thread">
          {conversation.length ? (
            conversation.map((message) => (
              <article className={`chat-bubble chat-bubble--${message.role.toLowerCase()}`} key={message.messageId}>
                <div className="chat-bubble__meta">
                  <strong>{message.role}</strong>
                  <span>{formatTimestamp(message.createdAt)}</span>
                </div>
                <div className="chat-bubble__content">{renderMarkdown(message.content)}</div>
              </article>
            ))
          ) : (
            <div className="empty-state">
              <strong>No messages loaded yet.</strong>
              <p>Create a new session or choose one from the list to inspect the persisted thread.</p>
            </div>
          )}
        </div>

        <form className="chat-composer" onSubmit={handleSubmit}>
          <textarea
            className="field__input field__textarea"
            onChange={(event) => setComposer(event.target.value)}
            placeholder="Ask about your wallets, recent trades, or observed market trends..."
            rows="4"
            value={composer}
          />
          <div className="chat-composer__footer">
            {error ? <p className="feedback feedback--error">{error}</p> : null}
            <Button disabled={isLoading} type="submit">
              {isLoading ? 'Thinking...' : selectedSessionId ? 'Send message' : 'Start session'}
            </Button>
          </div>
        </form>
      </Card>
    </div>
  )
}

export default ChatPanel
