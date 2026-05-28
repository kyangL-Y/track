// ============================================================
// Grid Canvas — Theme Configuration
// Ported from teable/packages/sdk/src/components/grid/configs/gridTheme.ts
// ============================================================

export interface IGridTheme {
  // Background
  cellBg: string;
  cellBgHovered: string;
  cellBgSelected: string;
  cellBgGroupHeader: string;
  headerBg: string;
  headerBgHovered: string;
  headerBgSelected: string;
  rowHeaderBg: string;
  appendRowBg: string;
  appendRowBgHovered: string;

  // Text
  cellTextColor: string;
  headerTextColor: string;
  cellTextColorHighlight: string;
  groupHeaderTextColor: string;
  rowHeaderTextColor: string;
  unNamedColumnTextColor: string;
  columnStatisticTextColor: string;

  // Lines
  cellLineColor: string;
  cellLineColorActived: string;
  headerLineColor: string;
  groupHeaderLineColor: string;

  // Interactive
  cellBgChecked: string;
  cellDescriptionBg: string;
  checkboxBorderColor: string;
  checkboxBg: string;
  checkboxBgChecked: string;
  checkboxBgHovered: string;
  checkboxBgCheckedHovered: string;
  checkboxTickColor: string;
  columnResizeHandlerBg: string;
  columnFreezeHandlerBg: string;
  dropForbiddenColor: string;
  fillHandlerColor: string;

  // Selection
  selectionBg: string;
  selectionBorderColor: string;
  columnHeaderSelectionBg: string;
  rowHeaderSelectionBg: string;

  // Scrollbar
  scrollBarBg: string;
  scrollBarBgHovered: string;

  // Misc
  fontFamily: string;
  fontSize: number;
  fontSizeSM: number;
  fontSizeLG: number;
  iconSizeSM: number;
  iconSizeMD: number;
  iconSizeLG: number;
  staticWhite: string;
  staticBlack: string;
  brandColor: string;
  brandLight: string;
  warningColor: string;
  errorColor: string;
  violet: string;
  groupHeaderIconColor: string;
  tooltipBg: string;
  loadingBg: string;
}

export const gridTheme: IGridTheme = {
  // Background — 飞书色板
  cellBg: '#FFFFFF',
  cellBgHovered: '#F5F6F7',
  cellBgSelected: '#E8F0FE',
  cellBgGroupHeader: '#F7F8FA',
  headerBg: '#F7F8FA',
  headerBgHovered: '#EBEDF0',
  headerBgSelected: '#D0E4FF',
  rowHeaderBg: '#F7F8FA',
  appendRowBg: '#FFFFFF',
  appendRowBgHovered: '#F5F6F7',

  // Text
  cellTextColor: '#1F2329',
  headerTextColor: '#646A73',
  cellTextColorHighlight: '#2B5FD9',
  groupHeaderTextColor: '#1F2329',
  rowHeaderTextColor: '#8F959E',
  unNamedColumnTextColor: '#BBBFC4',
  columnStatisticTextColor: '#646A73',

  // Lines
  cellLineColor: '#E8E9EB',
  cellLineColorActived: '#2B5FD9',
  headerLineColor: '#E8E9EB',
  groupHeaderLineColor: '#D0D3D6',

  // Interactive
  cellBgChecked: '#E8F0FE',
  cellDescriptionBg: '#1F2329',
  checkboxBorderColor: '#BBBFC4',
  checkboxBg: '#FFFFFF',
  checkboxBgChecked: '#2B5FD9',
  checkboxBgHovered: '#F0F4FF',
  checkboxBgCheckedHovered: '#2554C7',
  checkboxTickColor: '#FFFFFF',
  columnResizeHandlerBg: '#2B5FD9',
  columnFreezeHandlerBg: '#2B5FD9',
  dropForbiddenColor: '#F54A45',
  fillHandlerColor: '#2B5FD9',

  // Selection
  selectionBg: 'rgba(43,95,217,0.1)',
  selectionBorderColor: '#2B5FD9',
  columnHeaderSelectionBg: 'rgba(43,95,217,0.08)',
  rowHeaderSelectionBg: 'rgba(43,95,217,0.08)',

  // Scrollbar
  scrollBarBg: 'rgba(0,0,0,0.2)',
  scrollBarBgHovered: 'rgba(0,0,0,0.35)',

  // Misc
  fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
  fontSize: 13,
  fontSizeSM: 11,
  fontSizeLG: 15,
  iconSizeSM: 12,
  iconSizeMD: 16,
  iconSizeLG: 20,
  staticWhite: '#FFFFFF',
  staticBlack: '#000000',
  brandColor: '#2B5FD9',
  brandLight: '#E8F0FE',
  warningColor: '#FFAA00',
  errorColor: '#F54A45',
  violet: '#7B5CE6',
  groupHeaderIconColor: '#8F959E',
  tooltipBg: '#1F2329',
  loadingBg: 'rgba(255,255,255,0.8)',
};
