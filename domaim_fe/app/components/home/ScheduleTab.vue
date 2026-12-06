<script setup lang="ts">
// 내 일정 캘린더: 회원마다 자기 일정만 보고 등록·수정·삭제한다
interface Schedule {
  id: number
  title: string
  memo: string | null
  startDate: string // 2026-12-06
  endDate: string
  startTime: string | null // 14:30, 없으면 종일
  endTime: string | null
  color: ColorKey
}

type ColorKey = 'primary' | 'error' | 'success' | 'info' | 'warning' | 'neutral'

// Tailwind가 클래스를 찾을 수 있도록 색마다 전체 클래스 이름을 적어 둔다
const COLORS: Record<ColorKey, { label: string, chip: string, dot: string }> = {
  primary: { label: '주황', chip: 'bg-primary/15 text-primary', dot: 'bg-primary' },
  error: { label: '빨강', chip: 'bg-error/15 text-error', dot: 'bg-error' },
  success: { label: '초록', chip: 'bg-success/15 text-success', dot: 'bg-success' },
  info: { label: '파랑', chip: 'bg-info/15 text-info', dot: 'bg-info' },
  warning: { label: '노랑', chip: 'bg-warning/20 text-warning', dot: 'bg-warning' },
  neutral: { label: '회색', chip: 'bg-accented text-toned', dot: 'bg-inverted/60' }
}
const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']

const api = useApi()
const toast = useToast()

// 날짜는 시간대 문제가 없도록 'YYYY-MM-DD' 문자열로 다룬다
function toKey(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}
function fromKey(key: string) {
  const [y, m, d] = key.split('-').map(Number)
  return new Date(y!, m! - 1, d!)
}
function addDays(date: Date, days: number) {
  const next = new Date(date)
  next.setDate(next.getDate() + days)
  return next
}

const todayKey = toKey(new Date())
const month = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1)) // 보고 있는 달의 1일
const selectedKey = ref(todayKey)

// 달력 한 화면: 1일이 있는 주의 일요일부터 6주(42일)
const days = computed(() => {
  const start = addDays(month.value, -month.value.getDay())
  return Array.from({ length: 42 }, (_, i) => {
    const date = addDays(start, i)
    return { key: toKey(date), day: date.getDate(), weekday: date.getDay(), inMonth: date.getMonth() === month.value.getMonth() }
  })
})
const range = computed(() => ({ from: days.value[0]!.key, to: days.value[41]!.key }))

const { data: schedules, status, refresh } = useLazyAsyncData(
  'schedules',
  () => api<Schedule[]>('/schedules', { query: range.value }),
  { server: false, default: () => [], watch: [range] }
)

// 날짜별 일정: 여러 날 일정은 걸친 날마다 보여준다
const byDay = computed(() => {
  const map = new Map<string, Schedule[]>()
  for (const item of schedules.value) {
    const from = item.startDate > range.value.from ? item.startDate : range.value.from
    const to = item.endDate < range.value.to ? item.endDate : range.value.to
    for (let d = fromKey(from); toKey(d) <= to; d = addDays(d, 1)) {
      const key = toKey(d)
      if (!map.has(key)) map.set(key, [])
      map.get(key)!.push(item)
    }
  }
  return map
})

const monthLabel = computed(() => `${month.value.getFullYear()}년 ${month.value.getMonth() + 1}월`)
const selectedLabel = computed(() => {
  const date = fromKey(selectedKey.value)
  return `${date.getMonth() + 1}월 ${date.getDate()}일 (${WEEKDAYS[date.getDay()]})`
})
const selectedSchedules = computed(() => byDay.value.get(selectedKey.value) ?? [])

function moveMonth(diff: number) {
  month.value = new Date(month.value.getFullYear(), month.value.getMonth() + diff, 1)
}

function goToday() {
  month.value = new Date(new Date().getFullYear(), new Date().getMonth(), 1)
  selectedKey.value = todayKey
}

// 다른 달 날짜를 누르면 그 달로 넘어간다
function selectDay(key: string) {
  selectedKey.value = key
  const date = fromKey(key)
  if (date.getMonth() !== month.value.getMonth()) month.value = new Date(date.getFullYear(), date.getMonth(), 1)
}

function timeLabel(item: Schedule) {
  const multiDay = item.startDate !== item.endDate
  const short = (key: string) => `${Number(key.slice(5, 7))}/${Number(key.slice(8, 10))}`
  if (!item.startTime) return multiDay ? `${short(item.startDate)} ~ ${short(item.endDate)} · 종일` : '종일'
  return multiDay
    ? `${short(item.startDate)} ${item.startTime} ~ ${short(item.endDate)} ${item.endTime}`
    : `${item.startTime} ~ ${item.endTime}`
}

// ── 등록·수정 창 ──
const open = ref(false)
const saving = ref(false)
const confirmDelete = ref(false)
const formError = ref('')
const form = reactive({
  id: null as number | null,
  title: '',
  startDate: todayKey,
  endDate: todayKey,
  allDay: true,
  startTime: '09:00',
  endTime: '10:00',
  color: 'primary' as ColorKey,
  memo: ''
})

function openCreate(dateKey = selectedKey.value) {
  Object.assign(form, { id: null, title: '', startDate: dateKey, endDate: dateKey, allDay: true, startTime: '09:00', endTime: '10:00', color: 'primary', memo: '' })
  formError.value = ''
  confirmDelete.value = false
  open.value = true
}

function openEdit(item: Schedule) {
  Object.assign(form, {
    id: item.id,
    title: item.title,
    startDate: item.startDate,
    endDate: item.endDate,
    allDay: !item.startTime,
    startTime: item.startTime ?? '09:00',
    endTime: item.endTime ?? '10:00',
    color: item.color,
    memo: item.memo ?? ''
  })
  formError.value = ''
  confirmDelete.value = false
  open.value = true
}

// 시작일을 종료일 뒤로 옮기면 종료일도 따라간다
watch(() => form.startDate, (value) => {
  if (value && form.endDate < value) form.endDate = value
})

async function save() {
  if (!form.title.trim()) return (formError.value = '제목을 입력해주세요.')
  if (!form.startDate) return (formError.value = '날짜를 선택해주세요.')
  if (form.endDate < form.startDate) return (formError.value = '종료일이 시작일보다 빨라요.')
  if (!form.allDay && form.startDate === form.endDate && form.endTime < form.startTime) return (formError.value = '종료 시간이 시작 시간보다 빨라요.')
  saving.value = true
  formError.value = ''
  const body = {
    title: form.title,
    memo: form.memo,
    startDate: form.startDate,
    endDate: form.endDate,
    startTime: form.allDay ? null : form.startTime,
    endTime: form.allDay ? null : form.endTime,
    color: form.color
  }
  try {
    if (form.id) await api(`/schedules/${form.id}`, { method: 'PUT', body })
    else await api('/schedules', { method: 'POST', body })
    toast.add({ title: form.id ? '일정을 수정했어요.' : '일정을 등록했어요.', color: 'success', icon: 'i-lucide-calendar-check' })
    open.value = false
    selectDay(form.startDate)
    await refresh()
  } catch (error) {
    formError.value = apiErrorMessage(error, '저장하지 못했어요.')
  } finally {
    saving.value = false
  }
}

async function remove() {
  if (!form.id) return
  if (!confirmDelete.value) return (confirmDelete.value = true) // 한 번 더 눌러야 삭제
  saving.value = true
  try {
    await api(`/schedules/${form.id}`, { method: 'DELETE' })
    toast.add({ title: '일정을 삭제했어요.', color: 'success' })
    open.value = false
    await refresh()
  } catch (error) {
    formError.value = apiErrorMessage(error, '삭제하지 못했어요.')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="space-y-6">
    <div class="text-center">
      <h2 class="text-2xl font-bold text-highlighted">
        내 일정
      </h2>
      <p class="mt-1 text-muted">
        나만 볼 수 있는 일정 캘린더예요. 날짜를 누르고 일정을 추가해 보세요
      </p>
    </div>

    <div class="grid gap-6 lg:grid-cols-3">
      <!-- 달력 -->
      <UCard
        class="rounded-2xl lg:col-span-2"
        :ui="{ body: 'p-3 sm:p-5' }"
      >
        <div class="mb-4 flex flex-wrap items-center justify-between gap-2">
          <div class="flex items-center gap-1">
            <UButton
              color="neutral"
              variant="ghost"
              icon="i-lucide-chevron-left"
              aria-label="이전 달"
              @click="moveMonth(-1)"
            />
            <h3 class="min-w-32 text-center text-lg font-bold tabular-nums text-highlighted">
              {{ monthLabel }}
            </h3>
            <UButton
              color="neutral"
              variant="ghost"
              icon="i-lucide-chevron-right"
              aria-label="다음 달"
              @click="moveMonth(1)"
            />
            <UIcon
              v-if="status === 'pending'"
              name="i-lucide-loader-circle"
              class="size-4 animate-spin text-dimmed"
            />
          </div>
          <div class="flex gap-2">
            <UButton
              color="neutral"
              variant="outline"
              size="sm"
              label="오늘"
              @click="goToday"
            />
            <UButton
              size="sm"
              icon="i-lucide-plus"
              label="일정 추가"
              @click="openCreate()"
            />
          </div>
        </div>

        <UAlert
          v-if="status === 'error'"
          color="error"
          variant="subtle"
          icon="i-lucide-circle-alert"
          title="일정을 불러오지 못했어요"
          class="mb-3"
          :actions="[{ label: '다시 시도', color: 'error', variant: 'outline', onClick: () => refresh() }]"
        />

        <div class="grid grid-cols-7 text-center text-xs font-semibold">
          <div
            v-for="(name, i) in WEEKDAYS"
            :key="name"
            class="pb-2"
            :class="i === 0 ? 'text-error' : i === 6 ? 'text-info' : 'text-muted'"
          >
            {{ name }}
          </div>
        </div>
        <div class="grid grid-cols-7 overflow-hidden rounded-xl border border-default">
          <button
            v-for="cell in days"
            :key="cell.key"
            type="button"
            class="flex min-h-16 flex-col gap-1 border-default p-1 text-left transition hover:bg-elevated sm:min-h-24 sm:p-1.5 [&:not(:nth-child(7n))]:border-r [&:nth-child(n+8)]:border-t"
            :class="[
              cell.key === selectedKey ? 'bg-primary/10 ring-2 ring-inset ring-primary' : '',
              cell.inMonth ? '' : 'bg-muted/40'
            ]"
            :aria-label="`${cell.key} 일정 ${(byDay.get(cell.key) ?? []).length}개`"
            :aria-pressed="cell.key === selectedKey"
            @click="selectDay(cell.key)"
            @dblclick="openCreate(cell.key)"
          >
            <span
              class="flex size-6 items-center justify-center rounded-full text-xs font-semibold tabular-nums"
              :class="[
                cell.key === todayKey ? 'bg-primary text-inverted' : cell.weekday === 0 ? 'text-error' : cell.weekday === 6 ? 'text-info' : 'text-highlighted',
                cell.inMonth ? '' : 'opacity-40'
              ]"
            >{{ cell.day }}</span>
            <!-- 넓은 화면: 제목 칩 / 좁은 화면: 점 -->
            <span class="hidden w-full flex-col gap-0.5 sm:flex">
              <span
                v-for="item in (byDay.get(cell.key) ?? []).slice(0, 3)"
                :key="item.id"
                class="truncate rounded px-1 py-0.5 text-[11px] leading-tight font-medium"
                :class="COLORS[item.color].chip"
              >{{ item.startTime && item.startDate === cell.key ? `${item.startTime} ` : '' }}{{ item.title }}</span>
              <span
                v-if="(byDay.get(cell.key) ?? []).length > 3"
                class="px-1 text-[11px] text-dimmed"
              >+{{ (byDay.get(cell.key) ?? []).length - 3 }}개 더</span>
            </span>
            <span class="flex flex-wrap gap-0.5 sm:hidden">
              <span
                v-for="item in (byDay.get(cell.key) ?? []).slice(0, 4)"
                :key="item.id"
                class="size-1.5 rounded-full"
                :class="COLORS[item.color].dot"
              />
            </span>
          </button>
        </div>
        <p class="mt-2 text-right text-xs text-dimmed">
          날짜를 두 번 누르면 바로 일정을 추가할 수 있어요
        </p>
      </UCard>

      <!-- 선택한 날의 일정 -->
      <UCard class="rounded-2xl">
        <template #header>
          <div class="flex items-center justify-between gap-2">
            <h3 class="font-bold text-highlighted">
              {{ selectedLabel }}
            </h3>
            <UButton
              size="xs"
              variant="soft"
              icon="i-lucide-plus"
              label="추가"
              @click="openCreate()"
            />
          </div>
        </template>

        <div
          v-if="!selectedSchedules.length"
          class="py-8 text-center text-sm text-muted"
        >
          <UIcon
            name="i-lucide-calendar-heart"
            class="size-8 text-primary"
          />
          <p class="mt-2">
            이 날은 일정이 없어요
          </p>
        </div>
        <ul
          v-else
          class="space-y-2"
        >
          <li
            v-for="item in selectedSchedules"
            :key="item.id"
          >
            <button
              type="button"
              class="flex w-full gap-3 rounded-xl border border-default p-3 text-left transition hover:border-primary/40 hover:bg-elevated"
              @click="openEdit(item)"
            >
              <span
                class="mt-1 w-1 shrink-0 self-stretch rounded-full"
                :class="COLORS[item.color].dot"
              />
              <span class="min-w-0 flex-1">
                <span class="block truncate font-semibold text-highlighted">{{ item.title }}</span>
                <span class="mt-0.5 flex items-center gap-1 text-xs text-muted">
                  <UIcon
                    name="i-lucide-clock"
                    class="size-3.5"
                  />
                  {{ timeLabel(item) }}
                </span>
                <span
                  v-if="item.memo"
                  class="mt-1 line-clamp-2 block whitespace-pre-line text-sm text-toned"
                >{{ item.memo }}</span>
              </span>
              <UIcon
                name="i-lucide-pencil"
                class="size-4 shrink-0 text-dimmed"
              />
            </button>
          </li>
        </ul>
      </UCard>
    </div>

    <!-- 등록·수정 창 -->
    <UModal
      v-model:open="open"
      :title="form.id ? '일정 수정' : '일정 추가'"
      description="나만 볼 수 있는 일정이에요."
    >
      <template #body>
        <form
          id="schedule-form"
          class="space-y-4"
          @submit.prevent="save"
        >
          <UFormField
            label="제목"
            required
          >
            <UInput
              v-model="form.title"
              placeholder="예) 제빵 수업, 친구 생일"
              :maxlength="100"
              size="lg"
              class="w-full"
              autofocus
            />
          </UFormField>

          <div class="grid grid-cols-2 gap-3">
            <UFormField label="시작일">
              <UInput
                v-model="form.startDate"
                type="date"
                class="w-full"
              />
            </UFormField>
            <UFormField label="종료일">
              <UInput
                v-model="form.endDate"
                type="date"
                :min="form.startDate"
                class="w-full"
              />
            </UFormField>
          </div>

          <USwitch
            v-model="form.allDay"
            label="종일"
          />
          <div
            v-if="!form.allDay"
            class="grid grid-cols-2 gap-3"
          >
            <UFormField label="시작 시간">
              <UInput
                v-model="form.startTime"
                type="time"
                class="w-full"
              />
            </UFormField>
            <UFormField label="종료 시간">
              <UInput
                v-model="form.endTime"
                type="time"
                class="w-full"
              />
            </UFormField>
          </div>

          <UFormField label="색상">
            <div class="flex flex-wrap gap-2">
              <button
                v-for="(info, key) in COLORS"
                :key="key"
                type="button"
                class="flex size-8 items-center justify-center rounded-full ring-offset-2 ring-offset-(--ui-bg) transition"
                :class="[info.dot, form.color === key ? 'ring-2 ring-(--ui-border-inverted)' : 'opacity-70 hover:opacity-100']"
                :aria-label="info.label"
                :aria-pressed="form.color === key"
                @click="form.color = key"
              >
                <UIcon
                  v-if="form.color === key"
                  name="i-lucide-check"
                  class="size-4 text-white"
                />
              </button>
            </div>
          </UFormField>

          <UFormField label="메모">
            <UTextarea
              v-model="form.memo"
              :rows="3"
              :maxlength="500"
              autoresize
              placeholder="장소, 준비물 등"
              class="w-full"
            />
          </UFormField>

          <p
            v-if="formError"
            class="text-sm text-error"
          >
            {{ formError }}
          </p>
        </form>
      </template>
      <template #footer>
        <div class="flex w-full items-center gap-2">
          <UButton
            v-if="form.id"
            color="error"
            :variant="confirmDelete ? 'solid' : 'ghost'"
            icon="i-lucide-trash-2"
            :label="confirmDelete ? '정말 삭제할까요?' : '삭제'"
            :loading="saving && confirmDelete"
            @click="remove"
          />
          <div class="ml-auto flex gap-2">
            <UButton
              color="neutral"
              variant="ghost"
              label="취소"
              @click="open = false"
            />
            <UButton
              type="submit"
              form="schedule-form"
              icon="i-lucide-check"
              label="저장"
              :loading="saving && !confirmDelete"
            />
          </div>
        </div>
      </template>
    </UModal>
  </div>
</template>
