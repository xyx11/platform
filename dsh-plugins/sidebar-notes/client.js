/**
 * Sidebar Notes — a tiny local notepad in the DSH left sidebar.
 *
 * The client half owns everything: one `sidebar.panellist` entry and the main
 * panel selected by the same id. Notes stay in this browser's localStorage;
 * no Host service or network request is involved.
 */
window.__ModuleLoader__.load({
  id: '@local/dsh-sidebar-notes',
  factory(require) {
    const React = require('react')
    const h = React.createElement
    const { useCallback, useEffect, useRef, useState } = React

    const NS = 'sidebar-notes'
    const PANEL_ID = 'notes'
    const STORAGE_KEY = 'dsh.sidebar-notes.v1'
    const STYLE_ID = 'dsh-sidebar-notes-style'
    const graphemeSegmenter =
      typeof Intl !== 'undefined' && typeof Intl.Segmenter === 'function'
        ? new Intl.Segmenter(undefined, { granularity: 'grapheme' })
        : null

    function countCharacters(text) {
      if (graphemeSegmenter === null) return Array.from(text).length
      return Array.from(graphemeSegmenter.segment(text)).length
    }

    const zh = {
      panel: '便签',
      title: '便签',
      subtitle: '随手记下想法，内容只保存在这台设备上。',
      editorLabel: '便签内容',
      placeholder: '写点什么…',
      clear: '清除',
      clearLabel: '清除便签内容',
      clearConfirm: '清除全部便签内容？',
      clearConfirmYes: '清除',
      cancel: '取消',
      localOnly: '仅保存在此浏览器',
      saving: '正在保存…',
      saved: '已保存',
      saveFailed: '无法保存：浏览器存储不可用',
      characters: '{count} 个字符',
      charactersOne: '{count} 个字符',
    }

    const en = {
      panel: 'Notes',
      title: 'Notes',
      subtitle: 'Jot down a thought. It stays on this device.',
      editorLabel: 'Note content',
      placeholder: 'Write something…',
      clear: 'Clear',
      clearLabel: 'Clear note content',
      clearConfirm: 'Clear all note content?',
      clearConfirmYes: 'Clear',
      cancel: 'Cancel',
      localOnly: 'Saved in this browser only',
      saving: 'Saving…',
      saved: 'Saved',
      saveFailed: 'Could not save: browser storage is unavailable',
      characters: '{count} characters',
      charactersOne: '{count} character',
    }

    const STYLES = `
.dsh-notes-page {
  display: flex;
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  background: var(--dsw-alias-bg-base);
  color: var(--dsw-alias-label-primary);
  font-size: 14px;
  line-height: 1.6;
}
.dsh-notes-scroll {
  flex: 1;
  min-width: 0;
  min-height: 0;
  overflow: auto;
  --dsh-scrollbar-width: 9px;
  --dsh-scrollbar-thumb-border: 2px;
}
.dsh-notes-content {
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: calc(880px + 2 * clamp(24px, 4vw, 48px));
  min-height: 100%;
  margin: 0 auto;
  padding: 28px clamp(24px, 4vw, 48px) 40px;
}
html[data-platform='darwin'] .dsh-notes-content {
  padding-top: calc(28px + var(--dsh-frame-top-clearance, 0px));
}
.dsh-notes-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px 16px;
  margin-bottom: 20px;
}
.dsh-notes-headingText {
  flex: 1 1 280px;
  min-width: 0;
}
.dsh-notes-heading h1 {
  margin: 0;
  font-size: 20px;
  line-height: 28px;
  font-weight: 500;
}
.dsh-notes-subtitle {
  margin: 4px 0 0;
  color: var(--dsw-alias-label-secondary);
  font-size: 13px;
  line-height: 20px;
}
.dsh-notes-clear {
  display: inline-flex;
  flex: none;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 10px;
  border: 1px solid transparent;
  border-radius: var(--dsw-radius-md);
  background: transparent;
  color: var(--dsw-alias-label-secondary);
  font: inherit;
  font-size: 13px;
  line-height: 20px;
  cursor: pointer;
  transition: background-color 120ms ease, color 120ms ease;
}
.dsh-notes-clear:hover:not(:disabled) {
  background: var(--dsw-alias-interactive-bg-hover);
  color: var(--dsw-alias-label-primary);
}
.dsh-notes-clear:disabled {
  opacity: 0.4;
  cursor: default;
}
.dsh-notes-clear:focus-visible,
.dsh-notes-button:focus-visible {
  outline: 2px solid var(--dsw-alias-brand-primary);
  outline-offset: 2px;
}
.dsh-notes-card {
  box-sizing: border-box;
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  min-width: 0;
  min-height: 320px;
  overflow: hidden;
  border: 1px solid var(--dsw-alias-border-l1);
  border-radius: var(--dsw-radius-lg);
  background: var(--dsw-alias-bg-layer-1);
  transition: border-color 120ms ease, box-shadow 120ms ease;
}
.dsh-notes-card:focus-within {
  border-color: var(--dsw-alias-brand-primary);
  box-shadow: 0 0 0 1px var(--dsw-alias-brand-primary);
}
.dsh-notes-textarea {
  box-sizing: border-box;
  flex: 1 1 auto;
  width: 100%;
  min-height: 220px;
  margin: 0;
  padding: 16px 20px 12px;
  border: 0;
  outline: none;
  resize: none;
  background: transparent;
  color: inherit;
  caret-color: var(--dsw-alias-brand-primary);
  font-family: inherit;
  font-size: 15px;
  line-height: 1.75;
}
.dsh-notes-textarea::placeholder {
  color: var(--dsw-alias-label-tertiary);
}
.dsh-notes-confirm {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 12px;
  padding: 10px 16px 10px 20px;
  border-bottom: 1px solid var(--dsw-alias-border-l1);
  background: var(--dsw-alias-bg-layer-2);
  font-size: 13px;
}
.dsh-notes-confirmText {
  color: var(--dsw-alias-label-primary);
}
.dsh-notes-confirmActions {
  display: inline-flex;
  gap: 8px;
}
.dsh-notes-button {
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--dsw-alias-border-l2);
  border-radius: var(--dsw-radius-md);
  background: transparent;
  color: var(--dsw-alias-label-primary);
  font: inherit;
  font-size: 13px;
  line-height: 20px;
  cursor: pointer;
}
.dsh-notes-button:hover {
  background: var(--dsw-alias-interactive-bg-hover);
}
.dsh-notes-danger {
  border-color: color-mix(in srgb, var(--dsw-alias-state-error-primary) 35%, transparent);
  color: var(--dsw-alias-state-error-primary);
}
.dsh-notes-danger:hover {
  background: var(--dsw-alias-interactive-bg-hover-danger);
}
.dsh-notes-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 16px 9px 20px;
  border-top: 1px solid var(--dsw-alias-border-l1);
  color: var(--dsw-alias-label-secondary);
  font-size: 12px;
  line-height: 18px;
}
.dsh-notes-status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
}
.dsh-notes-status svg {
  flex: none;
}
.dsh-notes-statusError {
  color: var(--dsw-alias-state-error-primary);
}
.dsh-notes-count {
  flex: none;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.dsh-notes-srOnly {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
@media (max-width: 767px) {
  .dsh-notes-content {
    padding-inline: 20px;
    padding-bottom: 24px;
  }
  .dsh-notes-card {
    min-height: 260px;
  }
  .dsh-notes-textarea {
    padding: 14px 14px 10px;
  }
  .dsh-notes-confirm {
    padding: 10px 12px 10px 14px;
  }
  .dsh-notes-footer {
    padding: 8px 12px 9px 14px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .dsh-notes-clear,
  .dsh-notes-card {
    transition: none;
  }
}
`

    function installStyles() {
      const existing = document.getElementById(STYLE_ID)
      if (existing !== null) existing.remove()
      const style = document.createElement('style')
      style.id = STYLE_ID
      style.textContent = STYLES
      document.head.appendChild(style)
      return () => {
        if (style.isConnected) style.remove()
      }
    }

    function readInitial() {
      try {
        const value = window.localStorage.getItem(STORAGE_KEY)
        return { value: value === null ? '' : value, unavailable: false }
      } catch {
        return { value: '', unavailable: true }
      }
    }

    function NotesIcon({ size }) {
      return h(
        'svg',
        {
          width: size,
          height: size,
          viewBox: '0 0 24 24',
          fill: 'none',
          'aria-hidden': 'true',
          focusable: 'false',
          style: { display: 'block' },
        },
        h('path', {
          d: 'M6.3 3.9h6.9L18.4 9v10a1.6 1.6 0 0 1-1.6 1.6H6.3a1.6 1.6 0 0 1-1.6-1.6V5.5a1.6 1.6 0 0 1 1.6-1.6Z',
          stroke: 'currentColor',
          strokeWidth: 1.7,
          strokeLinejoin: 'round',
        }),
        h('path', {
          d: 'M13.2 3.9V9h5.2',
          stroke: 'currentColor',
          strokeWidth: 1.7,
          strokeLinejoin: 'round',
          strokeLinecap: 'round',
        }),
        h('path', {
          d: 'M8.3 12.6h7.4M8.3 16.3h4.6',
          stroke: 'currentColor',
          strokeWidth: 1.7,
          strokeLinecap: 'round',
        }),
      )
    }

    function TrashIcon() {
      return h(
        'svg',
        { width: 14, height: 14, viewBox: '0 0 16 16', fill: 'none', 'aria-hidden': 'true', focusable: 'false' },
        h('path', {
          d: 'M2.75 4.25h10.5M6.25 4.25V3a.75.75 0 0 1 .75-.75h2a.75.75 0 0 1 .75.75v1.25M4.25 4.25l.45 8.1a1 1 0 0 0 1 .9h4.6a1 1 0 0 0 1-.9l.45-8.1M6.75 6.75v3.9M9.25 6.75v3.9',
          stroke: 'currentColor',
          strokeWidth: 1.3,
          strokeLinecap: 'round',
          strokeLinejoin: 'round',
        }),
      )
    }

    function CheckIcon() {
      return h(
        'svg',
        { width: 12, height: 12, viewBox: '0 0 12 12', fill: 'none', 'aria-hidden': 'true', focusable: 'false' },
        h('path', {
          d: 'M2.25 6.3 4.9 8.8 9.75 3.4',
          stroke: 'currentColor',
          strokeWidth: 1.4,
          strokeLinecap: 'round',
          strokeLinejoin: 'round',
        }),
      )
    }

    function NotesPage(props) {
      const t = props.t
      const [initial] = useState(readInitial)
      const [note, setNote] = useState(initial.value)
      const [status, setStatus] = useState(
        initial.unavailable ? 'error' : initial.value.length > 0 ? 'saved' : 'idle',
      )
      const [confirming, setConfirming] = useState(false)
      const textareaRef = useRef(null)
      const clearButtonRef = useRef(null)
      const latestNoteRef = useRef(initial.value)
      const lastSavedRef = useRef(initial.value)
      const dirtyRef = useRef(false)

      // Save after a short pause. Cleanup only cancels the pending timer; unmount
      // and pagehide are flushed separately below.
      useEffect(() => {
        if (note === lastSavedRef.current) return undefined
        setStatus('saving')
        const timer = window.setTimeout(() => {
          try {
            window.localStorage.setItem(STORAGE_KEY, note)
            lastSavedRef.current = note
            dirtyRef.current = latestNoteRef.current !== note
            setStatus('saved')
          } catch {
            setStatus('error')
          }
        }, 300)
        return () => window.clearTimeout(timer)
      }, [note])

      // Flush a pending edit when the panel unmounts, the page is hidden, or the
      // app closes inside the save window. A confirmed clear is written
      // synchronously, so closing right after clearing cannot restore old text.
      useEffect(() => {
        const flush = () => {
          if (!dirtyRef.current) return
          try {
            window.localStorage.setItem(STORAGE_KEY, latestNoteRef.current)
            lastSavedRef.current = latestNoteRef.current
            dirtyRef.current = false
          } catch {
            // The next mount reports the storage failure.
          }
        }
        window.addEventListener('pagehide', flush)
        window.addEventListener('beforeunload', flush)
        return () => {
          window.removeEventListener('pagehide', flush)
          window.removeEventListener('beforeunload', flush)
          flush()
        }
      }, [])

      // Keep a second DSH window on the same origin in sync, but never replace
      // unsaved local edits with a value from another window.
      useEffect(() => {
        const onStorage = (event) => {
          if (event.storageArea !== window.localStorage) return
          if (event.key !== null && event.key !== STORAGE_KEY) return
          if (dirtyRef.current) return
          const next = event.newValue === null ? '' : event.newValue
          lastSavedRef.current = next
          latestNoteRef.current = next
          setNote(next)
          setStatus('saved')
          setConfirming(false)
        }
        window.addEventListener('storage', onStorage)
        return () => window.removeEventListener('storage', onStorage)
      }, [])

      const cancelClear = useCallback(() => {
        setConfirming(false)
        window.requestAnimationFrame(() => {
          if (clearButtonRef.current !== null) clearButtonRef.current.focus()
        })
      }, [])

      // Escape belongs to the confirmation while it is open.
      useEffect(() => {
        if (!confirming) return undefined
        const onKeyDown = (event) => {
          if (event.key !== 'Escape') return
          event.preventDefault()
          event.stopPropagation()
          cancelClear()
        }
        window.addEventListener('keydown', onKeyDown, true)
        return () => window.removeEventListener('keydown', onKeyDown, true)
      }, [confirming, cancelClear])

      const clearNote = useCallback(() => {
        setConfirming(false)
        latestNoteRef.current = ''
        setNote('')
        try {
          window.localStorage.setItem(STORAGE_KEY, '')
          lastSavedRef.current = ''
          dirtyRef.current = false
          setStatus('saved')
        } catch {
          dirtyRef.current = true
          setStatus('error')
        }
        window.requestAnimationFrame(() => {
          if (textareaRef.current !== null) textareaRef.current.focus()
        })
      }, [])

      const onChange = useCallback((event) => {
        const value = event.target.value
        latestNoteRef.current = value
        dirtyRef.current = true
        setNote(value)
        setConfirming(false)
      }, [])

      let statusText = t('localOnly')
      if (status === 'saving') statusText = t('saving')
      else if (status === 'saved') statusText = t('saved')
      else if (status === 'error') statusText = t('saveFailed')

      const count = countCharacters(note)
      const countText = count === 1 ? t('charactersOne', { count }) : t('characters', { count })

      return h(
        'div',
        { className: 'dsh-notes-page' },
        h(
          'div',
          { className: 'dsh-notes-scroll' },
          h(
            'div',
            { className: 'dsh-notes-content' },
            h(
              'header',
              { className: 'dsh-notes-heading' },
              h(
                'div',
                { className: 'dsh-notes-headingText' },
                h('h1', null, t('title')),
                h('p', { className: 'dsh-notes-subtitle' }, t('subtitle')),
              ),
              h(
                'button',
                {
                  ref: clearButtonRef,
                  type: 'button',
                  className: 'dsh-notes-clear',
                  disabled: note.length === 0,
                  'aria-label': t('clearLabel'),
                  onClick: () => setConfirming(true),
                },
                h(TrashIcon),
                h('span', { 'aria-hidden': 'true' }, t('clear')),
              ),
            ),
            h(
              'section',
              { className: 'dsh-notes-card', 'aria-label': t('editorLabel') },
              confirming
                ? h(
                    'div',
                    { className: 'dsh-notes-confirm', role: 'alert' },
                    h('span', { className: 'dsh-notes-confirmText' }, t('clearConfirm')),
                    h(
                      'span',
                      { className: 'dsh-notes-confirmActions' },
                      h(
                        'button',
                        { type: 'button', className: 'dsh-notes-button', autoFocus: true, onClick: cancelClear },
                        t('cancel'),
                      ),
                      h(
                        'button',
                        { type: 'button', className: 'dsh-notes-button dsh-notes-danger', onClick: clearNote },
                        t('clearConfirmYes'),
                      ),
                    ),
                  )
                : null,
              h('label', { className: 'dsh-notes-srOnly', htmlFor: 'dsh-notes-textarea' }, t('editorLabel')),
              h('textarea', {
                id: 'dsh-notes-textarea',
                ref: textareaRef,
                className: 'dsh-notes-textarea',
                value: note,
                placeholder: t('placeholder'),
                onChange,
                spellCheck: true,
              }),
              h(
                'footer',
                { className: 'dsh-notes-footer' },
                h(
                  'span',
                  {
                    className:
                      'dsh-notes-status' + (status === 'error' ? ' dsh-notes-statusError' : ''),
                    role: 'status',
                    'aria-live': 'polite',
                  },
                  status === 'saved' ? h(CheckIcon) : null,
                  h('span', null, statusText),
                ),
                h('span', { className: 'dsh-notes-count' }, countText),
              ),
            ),
          ),
        ),
      )
    }

    return {
      inject: ['slots', 'locale'],
      apply(ctx) {
        ctx.effect(() => installStyles(), 'sidebar-notes: styles')
        ctx.effect(() => ctx.locale.register(NS, { zh, en }), 'sidebar-notes: dictionaries')
        const t = ctx.locale.bind(NS)

        ctx.slots.inject('main', () =>
          ctx.slots.register(
            {
              name: 'main',
              key: PANEL_ID,
              locale: NS,
            },
            NotesPage,
          ),
        )
        ctx.slots.inject('sidebar.panellist', () =>
          ctx.slots.register(
            {
              name: 'sidebar.panellist',
              id: PANEL_ID,
              order: 30,
              locale: NS,
              label: () => t('panel'),
            },
            NotesIcon,
          ),
        )
      },
    }
  },
})
