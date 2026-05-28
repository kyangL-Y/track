module.exports = {
  // Configuration for size-limit
  [
    {
      path: 'dist/assets/index-*.js',
      limit: '300 KB',
    },
    {
      path: 'dist/assets/DocumentDetail-*.js',
      limit: '200 KB',
    },
    {
      path: 'dist/assets/Dashboard-*.js',
      limit: '150 KB',
    },
    {
      path: 'dist/assets/SmartTableIndex-*.js',
      limit: '100 KB',
    },
  ],
}