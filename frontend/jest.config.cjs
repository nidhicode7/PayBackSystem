module.exports = {
  preset: 'ts-jest',
  testEnvironment: 'jsdom',

  setupFilesAfterEnv: ['<rootDir>/src/tests/setup.ts'],


  transform: {
    '^.+\\.vue$': '@vue/vue3-jest',
    '^.+\\.tsx?$': ['ts-jest', { tsconfig: 'tsconfig.json' }],
    '^.+\\.m?jsx?$': 'babel-jest',
  },

  moduleFileExtensions: ['js', 'mjs', 'ts', 'json', 'vue'],
  
transformIgnorePatterns: [
  '/node_modules/(?!(@vue|vue-router|reka-ui|perfect-debounce|ohash|lucide-vue-next|vaul-vue|@vueuse)/)'
],

  testMatch: ['**/src/tests/**/*.test.ts'],

  moduleNameMapper: {
    '^@/components/ui/popover$': '<rootDir>/src/tests/mocks/uiPrimitives.ts',
    '^@/components/ui/select$': '<rootDir>/src/tests/mocks/uiPrimitives.ts',
    '^@/components/ui/form$': '<rootDir>/src/tests/mocks/uiForm.ts',
    '^@/components/ui/calendar$': '<rootDir>/src/tests/mocks/uiPrimitives.ts',
    '^@/components/ui/range-calendar$': '<rootDir>/src/tests/mocks/uiPrimitives.ts',
    '^@/components/ui/dialog$': '<rootDir>/src/tests/mocks/uiPrimitives.ts',
    '^@/components/ui/dropdown-menu$': '<rootDir>/src/tests/mocks/uiPrimitives.ts',
    '^@vue/test-utils$': '<rootDir>/node_modules/@vue/test-utils/dist/vue-test-utils.cjs.js',
    '^@/(.*)$': '<rootDir>/src/$1'
  },

}
