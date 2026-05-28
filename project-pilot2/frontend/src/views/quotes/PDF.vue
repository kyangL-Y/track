<template>
  <div ref="pdfContent" class="pdf-container">
    <LoadingSpinner v-if="loading" />

    <template v-else>
      <div class="pdf-page">
        <!-- 页面头部 -->
        <div class="pdf-header">
          <b>报价单</b>
        </div>

        <div class="pdf-content">
          <!-- 报价信息 -->
          <table class="info-table">
            <tbody>
              <tr>
                <td style="width: 50%">
                  <b>报价单号：</b>
                  <span>#{{ quote.id }}</span>
                </td>
                <td style="width: 50%">
                  <b>客户：</b>
                  <span>{{ quote.person?.name || '-' }}</span>
                </td>
              </tr>
              <tr>
                <td style="width: 50%">
                  <b>主题：</b>
                  <span>{{ quote.subject }}</span>
                </td>
                <td style="width: 50%">
                  <b>销售人员：</b>
                  <span>{{ quote.user?.name || '-' }}</span>
                </td>
              </tr>
              <tr>
                <td style="width: 50%">
                  <b>创建日期：</b>
                  <span>{{ formatDate(quote.createdAt) }}</span>
                </td>
                <td style="width: 50%">
                  <b>过期日期：</b>
                  <span>{{ formatDate(quote.expiredAt) }}</span>
                </td>
              </tr>
            </tbody>
          </table>

          <!-- 账单和配送地址 -->
          <table v-if="quote.billingAddress || quote.shippingAddress" class="address-table">
            <thead>
              <tr>
                <th v-if="quote.billingAddress" style="width: 50%">
                  <b>账单地址</b>
                </th>
                <th v-if="quote.shippingAddress" style="width: 50%">
                  <b>配送地址</b>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td v-if="quote.billingAddress" style="width: 50%">
                  <div>{{ quote.billingAddress.address }}</div>
                  <div>{{ quote.billingAddress.postcode }} {{ quote.billingAddress.city }}</div>
                  <div>{{ quote.billingAddress.state }}</div>
                  <div>{{ quote.billingAddress.country }}</div>
                </td>
                <td v-if="quote.shippingAddress" style="width: 50%">
                  <div>{{ quote.shippingAddress.address }}</div>
                  <div>{{ quote.shippingAddress.postcode }} {{ quote.shippingAddress.city }}</div>
                  <div>{{ quote.shippingAddress.state }}</div>
                  <div>{{ quote.shippingAddress.country }}</div>
                </td>
              </tr>
            </tbody>
          </table>

          <!-- 产品列表 -->
          <div class="items">
            <table class="items-table">
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>产品名称</th>
                  <th>单价</th>
                  <th>数量</th>
                  <th>金额</th>
                  <th>折扣</th>
                  <th>总计</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in quote.items" :key="item.id">
                  <td>{{ item.sku }}</td>
                  <td>{{ item.name }}</td>
                  <td>{{ formatPrice(item.price) }}</td>
                  <td class="text-center">{{ item.quantity }}</td>
                  <td class="text-center">{{ formatPrice(item.quantity * item.price) }}</td>
                  <td class="text-center">{{ formatPrice(item.discountAmount || 0) }}</td>
                  <td class="text-center">{{ formatPrice(item.total) }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- 汇总表 -->
          <div class="summary">
            <table class="summary-table">
              <tbody>
                <tr>
                  <td>小计</td>
                  <td>-</td>
                  <td>{{ formatPrice(quote.subTotal) }}</td>
                </tr>
                <tr v-if="quote.taxAmount">
                  <td>税额</td>
                  <td>-</td>
                  <td>{{ formatPrice(quote.taxAmount) }}</td>
                </tr>
                <tr>
                  <td>折扣</td>
                  <td>-</td>
                  <td>{{ formatPrice(quote.discountAmount) }}</td>
                </tr>
                <tr v-if="quote.adjustmentAmount">
                  <td>调整</td>
                  <td>-</td>
                  <td>{{ formatPrice(quote.adjustmentAmount) }}</td>
                </tr>
                <tr>
                  <td><strong>总计</strong></td>
                  <td><strong>-</strong></td>
                  <td>
                    <strong>{{ formatPrice(quote.grandTotal) }}</strong>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- 描述/备注 -->
          <div v-if="quote.description" class="description">
            <h4>备注</h4>
            <p>{{ quote.description }}</p>
          </div>
        </div>
      </div>

      <!-- 打印和下载按钮 -->
      <div class="action-buttons">
        <button type="button" class="primary-button" @click="printPDF">打印</button>
        <button type="button" class="secondary-button" :disabled="downloading" @click="downloadPDF">
          {{ downloading ? '生成中...' : '下载 PDF' }}
        </button>
      </div>
    </template>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { getQuote, downloadQuotePDF } from '@/api/quote'

  const route = useRoute()
  const router = useRouter()
  const quoteId = route.params.id
  const loading = ref(true)
  const downloading = ref(false)
  const pdfContent = ref(null)

  const quote = ref({
    id: null,
    subject: '',
    description: '',
    person: null,
    user: null,
    createdAt: '',
    expiredAt: '',
    billingAddress: null,
    shippingAddress: null,
    items: [],
    subTotal: 0,
    taxAmount: 0,
    discountAmount: 0,
    adjustmentAmount: 0,
    grandTotal: 0,
  })

  // 加载报价数据
  const loadQuote = async () => {
    loading.value = true
    try {
      const response = await getQuote(quoteId)
      const data = response
      quote.value = {
        id: data.id,
        subject: data.subject || '',
        description: data.description || '',
        person: data.person || null,
        user: data.user || null,
        createdAt: data.createdAt || '',
        expiredAt: data.expiredAt || '',
        billingAddress: data.billingAddress || null,
        shippingAddress: data.shippingAddress || null,
        items: data.items || [],
        subTotal: data.subTotal || 0,
        taxAmount: data.taxAmount || 0,
        discountAmount: data.discountAmount || 0,
        adjustmentAmount: data.adjustmentAmount || 0,
        grandTotal: data.grandTotal || 0,
      }
    } catch (error) {
      console.error('加载报价失败:', error)
      window.$toast.error('加载报价失败')
      router.push('/quotes')
    } finally {
      loading.value = false
    }
  }

  // 格式化日期
  const formatDate = dateString => {
    if (!dateString) return '-'
    try {
      const date = new Date(dateString)
      return date.toLocaleDateString('zh-CN')
    } catch {
      return dateString
    }
  }

  // 格式化价格
  const formatPrice = price => {
    return '¥' + (Number(price) || 0).toFixed(2)
  }

  // 打印 PDF
  const printPDF = () => {
    window.print()
  }

  // 下载 PDF - 优先调用后端API，fallback到前端生成
  const downloadPDF = async () => {
    downloading.value = true

    try {
      // 优先尝试后端 API
      const response = await downloadQuotePDF(quoteId)

      const blob = new Blob([response], { type: 'application/pdf' })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.setAttribute('download', `quote_${quoteId}.pdf`)
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)

      window.$toast.success('PDF 下载成功')
    } catch (error) {
      console.warn('后端PDF接口不可用，使用前端生成:', error)

      // fallback 到前端 html2pdf 生成
      try {
        await generatePDFFromHTML()
      } catch (htmlError) {
        console.error('前端生成PDF失败:', htmlError)
        window.$toast.error('PDF 生成失败')
      }
    } finally {
      downloading.value = false
    }
  }

  // 前端使用 html2pdf.js 生成 PDF
  const generatePDFFromHTML = async () => {
    // 动态加载 html2pdf
    if (!window.html2pdf) {
      await loadScript(
        'https://cdnjs.cloudflare.com/ajax/libs/html2pdf.js/0.10.1/html2pdf.bundle.min.js'
      )
    }

    const element = pdfContent.value?.querySelector('.pdf-page')
    if (!element) {
      throw new Error('PDF content not found')
    }

    const opt = {
      margin: 10,
      filename: `quote_${quoteId}.pdf`,
      image: { type: 'jpeg', quality: 0.98 },
      html2canvas: { scale: 2 },
      jsPDF: { unit: 'mm', format: 'a4', orientation: 'portrait' },
    }

    await window.html2pdf().set(opt).from(element).save()
    window.$toast.success('PDF 下载成功')
  }

  // 动态加载脚本
  const loadScript = src => {
    return new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = src
      script.onload = resolve
      script.onerror = reject
      document.head.appendChild(script)
    })
  }

  onMounted(() => {
    loadQuote()
  })
</script>

<style scoped>
  .pdf-container {
    max-width: 210mm;
    margin: 0 auto;
    padding: 20px;
    background: white;
  }

  .pdf-page {
    background: white;
    box-shadow: 0 0 10px rgba(0, 0, 0, 0.1);
  }

  .pdf-header {
    border-bottom: 1px solid #e9effc;
    text-align: center;
    font-size: 24px;
    text-transform: uppercase;
    color: #000dbb;
    padding: 24px 0;
    margin: 0;
  }

  .pdf-content {
    padding: 12px;
  }

  table {
    width: 100%;
    border-spacing: 1px 0;
    border-collapse: separate;
    margin-bottom: 16px;
    font-size: 10px;
  }

  .info-table td,
  .address-table td {
    padding: 9px 18px;
    border-bottom: 1px solid #e9effc;
    text-align: left;
    vertical-align: top;
  }

  .address-table thead th {
    background-color: #e9effc;
    color: #000dbb;
    padding: 6px 18px;
    text-align: left;
  }

  .items-table thead th {
    background-color: #e9effc;
    color: #000dbb;
    padding: 6px 18px;
    text-align: left;
  }

  .items-table tbody td {
    padding: 9px 18px;
    border-bottom: 1px solid #e9effc;
    text-align: left;
    vertical-align: top;
  }

  .text-center {
    text-align: center !important;
  }

  .summary {
    width: 100%;
    display: inline-block;
  }

  .summary-table {
    float: right;
    width: 250px;
    padding-top: 5px;
    padding-bottom: 5px;
    background-color: #e9effc;
    white-space: nowrap;
  }

  .summary-table td {
    padding: 5px 10px;
  }

  .summary-table td:nth-child(2) {
    text-align: center;
  }

  .summary-table td:nth-child(3) {
    text-align: right;
  }

  .description {
    margin-top: 20px;
    padding: 15px;
    background-color: #f9fafb;
    border-radius: 4px;
  }

  .description h4 {
    margin-bottom: 8px;
    font-weight: 600;
    color: #374151;
  }

  .description p {
    color: #6b7280;
    font-size: 12px;
  }

  .action-buttons {
    margin-top: 20px;
    display: flex;
    gap: 10px;
    justify-content: center;
  }

  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed;
  }

  @media print {
    .action-buttons {
      display: none;
    }

    .pdf-container {
      box-shadow: none;
      padding: 0;
    }

    .pdf-page {
      box-shadow: none;
    }
  }
</style>
