# Taskshelf – To-Do Management (React + Vite)

## Run
```bash
npm install
npm run dev      # http://localhost:5173
npm run build    # production build in /dist
```

## Features
- Add tasks quickly (type + Enter), edit details in a side panel
- Priority (High / Medium / Low), due date, notes
- Mark done, delete, search, filter (All / Active / Done), sort by due date or priority
- Overdue highlighting and progress bar
- Tasks are saved in the browser (localStorage)

## Structure
```
src/
  main.jsx
  App.jsx                  state + filtering + actions
  data.js                  constants, sample tasks, helpers
  styles.css               light + dark theme
  hooks/useLocalStorage.js saves tasks in the browser
  components/
    Stats.jsx              counts + progress bar
    FilterBar.jsx          search, filter chips, sort
    TaskItem.jsx           one task row
    TaskList.jsx           list + empty state
    TaskEditor.jsx         side panel to add / edit / delete
```
To use a backend later, replace `useLocalStorage` in `App.jsx` with `fetch` calls.
