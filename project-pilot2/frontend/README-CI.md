# ProjectPilot Frontend CI/CD

## 🚀 Quick Start

```bash
# Install dependencies
pnpm install

# Start development server
pnpm dev

# Build for production
pnpm build

# Run linting
pnpm lint:check

# Run type checking
pnpm type-check

# Run tests
pnpm test:coverage
```

## 📋 Quality Gates

### Pre-commit Checks
- ESLint passes without errors
- Prettier formatting applied
- TypeScript compilation succeeds
- Unit tests pass (>80% coverage)

### CI/CD Pipeline
1. **Code Quality & Tests**
   - Type check
   - Lint check
   - Format check
   - Tests with coverage

2. **Build & Analysis**
   - Build application
   - Bundle analysis
   - Size limits check

3. **Security Audit**
   - Dependency audit
   - Snyk security scan

4. **Deployment**
   - Preview for PRs
   - Production for main branch

## 📦 Bundle Size Limits

- Main bundle: < 300 KB
- DocumentDetail: < 200 KB
- Dashboard: < 150 KB
- SmartTableIndex: < 100 KB

## 🔧 Development Workflow

1. Create feature branch
2. Make changes
3. Run quality checks locally
4. Submit PR
5. CI/CD runs automatically
6. Merge after approval

## 📊 Performance Metrics

- Lighthouse score: >90
- First Contentful Paint: <1.5s
- Largest Contentful Paint: <2.5s
- Time to Interactive: <3.5s