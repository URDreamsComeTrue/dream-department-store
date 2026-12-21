import { ApiError } from '@/api/ApiError'
import { requireLength, requireMember, toIso } from '@/api/mock/routes/routeHelpers'
import { NOTE_MAX_LENGTH, NOTE_MIN_LENGTH } from '@/constants/policy'

// docs/api-spec.md 7장 "꿈 벽난로"를 흉내 냅니다.

const NOTE_MESSAGE = `쪽지는 ${NOTE_MIN_LENGTH}~${NOTE_MAX_LENGTH}자로 적어 주세요.`

function toResponse(note) {
  return { id: note.id, content: note.content, createdAt: toIso(note.createdAt) }
}

function addNote(ctx, memberId, content) {
  const note = { id: ctx.db.nextId('notes'), memberId, content, createdAt: ctx.now }
  ctx.state.notes.push(note)
  return note
}

export const nightmareRoutes = [
  {
    method: 'GET',
    path: '/me/nightmare-notes',
    handler(ctx) {
      const member = requireMember(ctx)
      const notes = ctx.state.notes
        .filter((note) => note.memberId === member.id)
        .sort((a, b) => b.id - a.id)
      return { notes: notes.map(toResponse) }
    },
  },
  {
    method: 'POST',
    path: '/me/nightmare-notes',
    handler(ctx) {
      const member = requireMember(ctx)
      const content = requireLength(
        ctx.body.content,
        NOTE_MIN_LENGTH,
        NOTE_MAX_LENGTH,
        NOTE_MESSAGE,
      )
      return toResponse(addNote(ctx, member.id, content))
    },
  },
  {
    method: 'POST',
    path: '/me/nightmare-notes/import',
    handler(ctx) {
      const member = requireMember(ctx)
      const contents = Array.isArray(ctx.body.contents) ? ctx.body.contents : []
      const notes = contents.map((content) =>
        addNote(
          ctx,
          member.id,
          requireLength(content, NOTE_MIN_LENGTH, NOTE_MAX_LENGTH, NOTE_MESSAGE),
        ),
      )
      return { imported: notes.length }
    },
  },
  {
    method: 'DELETE',
    path: '/me/nightmare-notes/:noteId',
    handler(ctx) {
      const member = requireMember(ctx)
      const id = Number(ctx.params.noteId)
      const index = ctx.state.notes.findIndex(
        (note) => note.id === id && note.memberId === member.id,
      )
      if (index === -1) {
        throw new ApiError(404, 'N001', '쪽지를 찾을 수 없어요.')
      }
      ctx.state.notes.splice(index, 1)
    },
  },
]
