import { LuBotMessageSquare, LuCircleUserRound, LuSlidersHorizontal, LuWalletCards } from 'react-icons/lu'

const actionItems = [
  {
    id: 'account',
    label: 'Account',
    detail: 'Manage your account',
    icon: LuCircleUserRound,
  },
  {
    id: 'chat',
    label: 'AI Assistant',
    detail: 'AI market assistant',
    icon: LuBotMessageSquare,
  },
  {
    id: 'portfolio',
    label: 'Portfolio',
    detail: 'Balances and trades',
    icon: LuWalletCards,
  },
  {
    id: 'preferences',
    label: 'Preferences',
    detail: 'Theme and workspace',
    icon: LuSlidersHorizontal,
  },
]

function ActionRail({ activePanel, isAuthenticated, onOpenPanel }) {
  return (
    <aside className="action-rail" aria-label="Workspace controls">
      <div className="action-rail__stack">
        {actionItems.map((item) => (
          <button
            aria-label={item.label}
            className="rail-action"
            data-active={activePanel === item.id}
            key={item.id}
            onClick={() => onOpenPanel(item.id)}
            title={item.label}
            type="button"
          >
            <span className="rail-action__icon" aria-hidden="true">
              <item.icon />
            </span>
          </button>
        ))}
      </div>
    </aside>
  )
}

export default ActionRail
