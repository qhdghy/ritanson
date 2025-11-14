#!/usr/bin/env node
/**
 * Extract DOCX to Markdown and export images
 * Usage: node scripts/extract-docx.js "docs/页面及功能介绍.docx" "docs/generated" "miniprogram/assets/images/pages"
 */
const fs = require('fs')
const path = require('path')
const mammoth = require('mammoth')
const TurndownService = require('turndown')

async function main() {
  const [inputPath, docsOutDir = 'docs/generated', imagesOutDir = 'miniprogram/assets/images/pages'] = process.argv.slice(2)
  if (!inputPath) {
    console.error('Usage: node scripts/extract-docx.js <inputDocx> [docsOutDir] [imagesOutDir]')
    process.exit(1)
  }

  // Ensure output directories exist
  fs.mkdirSync(docsOutDir, { recursive: true })
  fs.mkdirSync(imagesOutDir, { recursive: true })

  const docxBaseName = path.basename(inputPath, path.extname(inputPath))
  const imagesDir = path.join(imagesOutDir, docxBaseName)
  fs.mkdirSync(imagesDir, { recursive: true })

  const imageHandler = {
    convertImage: mammoth.images.inline(async element => {
      // Create deterministic file name
      const contentType = element.contentType || 'image/png'
      const ext = contentType.split('/')[1] || 'png'
      const fileName = `${Date.now()}_${Math.random().toString(36).slice(2, 8)}.${ext}`
      const filePath = path.join(imagesDir, fileName)
      const buffer = await element.read()
      await fs.promises.writeFile(filePath, buffer)
      // Return relative path for markdown
      const relPath = path.relative(docsOutDir, filePath).split(path.sep).join('/')
      return { src: relPath }
    })
  }

  // Convert docx to HTML first
  const result = await mammoth.convertToHtml({ path: inputPath }, { convertImage: imageHandler.convertImage })
  const html = result.value

  // Convert HTML to Markdown
  const td = new TurndownService({ headingStyle: 'atx', codeBlockStyle: 'fenced' })
  const markdown = td.turndown(html)

  // Write markdown file
  const mdOut = path.join(docsOutDir, `${docxBaseName}.md`)
  await fs.promises.writeFile(mdOut, markdown, 'utf8')

  console.log('DOCX extracted successfully:')
  console.log(' - Markdown:', mdOut)
  console.log(' - Images dir:', imagesDir)
}

main().catch(err => {
  console.error('Extraction failed:', err)
  process.exit(1)
})
