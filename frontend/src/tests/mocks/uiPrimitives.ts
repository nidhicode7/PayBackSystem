import { defineComponent, h } from 'vue'

const createPrimitive = (name: string) =>
  defineComponent({
    name,
    inheritAttrs: false,
    setup(_props, { attrs, slots }) {
      return () => h('div', attrs, slots.default?.())
    },
  })

export const Popover = createPrimitive('Popover')
export const PopoverContent = createPrimitive('PopoverContent')
export const PopoverTrigger = createPrimitive('PopoverTrigger')

export const Select = createPrimitive('Select')
export const SelectContent = createPrimitive('SelectContent')
export const SelectItem = createPrimitive('SelectItem')
export const SelectTrigger = createPrimitive('SelectTrigger')
export const SelectValue = createPrimitive('SelectValue')
export const SelectGroup = createPrimitive('SelectGroup')

export const Calendar = createPrimitive('Calendar')

export const RangeCalendar = createPrimitive('RangeCalendar')
export const RangeCalendarCell = createPrimitive('RangeCalendarCell')
export const RangeCalendarCellTrigger = createPrimitive('RangeCalendarCellTrigger')
export const RangeCalendarGrid = createPrimitive('RangeCalendarGrid')
export const RangeCalendarGridBody = createPrimitive('RangeCalendarGridBody')
export const RangeCalendarGridHead = createPrimitive('RangeCalendarGridHead')
export const RangeCalendarGridRow = createPrimitive('RangeCalendarGridRow')
export const RangeCalendarHeadCell = createPrimitive('RangeCalendarHeadCell')
export const RangeCalendarHeader = createPrimitive('RangeCalendarHeader')
export const RangeCalendarHeading = createPrimitive('RangeCalendarHeading')
export const RangeCalendarNextButton = createPrimitive('RangeCalendarNextButton')
export const RangeCalendarPrevButton = createPrimitive('RangeCalendarPrevButton')

export const Dialog = createPrimitive('Dialog')
export const DialogContent = createPrimitive('DialogContent')
export const DialogTrigger = createPrimitive('DialogTrigger')
export const DialogClose = createPrimitive('DialogClose')
export const DialogTitle = createPrimitive('DialogTitle')
export const DialogDescription = createPrimitive('DialogDescription')
export const DialogFooter = createPrimitive('DialogFooter')
export const DialogHeader = createPrimitive('DialogHeader')

export const DropdownMenu = createPrimitive('DropdownMenu')
export const DropdownMenuCheckboxItem = createPrimitive('DropdownMenuCheckboxItem')
export const DropdownMenuContent = createPrimitive('DropdownMenuContent')
export const DropdownMenuGroup = createPrimitive('DropdownMenuGroup')
export const DropdownMenuItem = createPrimitive('DropdownMenuItem')
export const DropdownMenuLabel = createPrimitive('DropdownMenuLabel')
export const DropdownMenuPortal = createPrimitive('DropdownMenuPortal')
export const DropdownMenuRadioGroup = createPrimitive('DropdownMenuRadioGroup')
export const DropdownMenuRadioItem = createPrimitive('DropdownMenuRadioItem')
export const DropdownMenuSeparator = createPrimitive('DropdownMenuSeparator')
export const DropdownMenuShortcut = createPrimitive('DropdownMenuShortcut')
export const DropdownMenuSub = createPrimitive('DropdownMenuSub')
export const DropdownMenuSubContent = createPrimitive('DropdownMenuSubContent')
export const DropdownMenuSubTrigger = createPrimitive('DropdownMenuSubTrigger')
export const DropdownMenuTrigger = createPrimitive('DropdownMenuTrigger')
