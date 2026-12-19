import { Routes } from '@angular/router';
import { Home, NewsPage } from './pages';

export const routes: Routes = [
  { path: '', component: Home, title: 'englinow · English, every day.' },
  { path: 'news/:slug', component: NewsPage },
];
